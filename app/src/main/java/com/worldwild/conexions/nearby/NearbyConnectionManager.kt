package com.worldwild.conexions.nearby

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.model.WireMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class NearbyConnectionManager(context: Context) : NearbyTransport {

    companion object {
        const val SERVICE_ID = "com.worldwild.conexions"
        private const val TAG = "NearbyConnectionManager"
    }

    private val connectionsClient: ConnectionsClient = Nearby.getConnectionsClient(context)

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _incoming = MutableSharedFlow<WireMessage>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.SUSPEND
    )
    override val incoming: SharedFlow<WireMessage> = _incoming.asSharedFlow()

    private var hasAcceptedConnection = false
    private var pendingRemoteName = ""

    private var discoveryJob: Job? = null
    private val pendingEndpoints = mutableListOf<String>()
    private var activePayload: PairingPayload? = null

    fun startAdvertising(code: String, displayName: String) {
        hasAcceptedConnection = false
        _state.value = ConnectionState.Advertising(code)

        val advertisingOptions = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_POINT_TO_POINT)
            .build()

        connectionsClient.startAdvertising(
            displayName,
            SERVICE_ID,
            connectionLifecycleCallback,
            advertisingOptions
        ).addOnFailureListener { e ->
            _state.value = ConnectionState.Error(-1, "Error al iniciar advertising: ${e.localizedMessage}")
        }
    }

    fun stopAdvertising() {
        connectionsClient.stopAdvertising()
        if (_state.value is ConnectionState.Advertising) {
            _state.value = ConnectionState.Idle
        }
    }

    fun startDiscovery(payload: PairingPayload, scope: CoroutineScope) {
        activePayload = payload
        pendingEndpoints.clear()
        hasAcceptedConnection = false
        _state.value = ConnectionState.Discovering

        val discoveryOptions = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_POINT_TO_POINT)
            .build()

        connectionsClient.startDiscovery(
            SERVICE_ID,
            endpointDiscoveryCallback,
            discoveryOptions
        ).addOnFailureListener { e ->
            _state.value = ConnectionState.Error(-1, "Error al iniciar discovery: ${e.localizedMessage}")
        }

        discoveryJob?.cancel()
        discoveryJob = scope.launch {
            delay(30 * 1000L)
            if (_state.value is ConnectionState.Discovering && pendingEndpoints.isEmpty()) {
                stopDiscovery()
                _state.value = ConnectionState.Error(-1, "No se encontró al anfitrión")
            }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        connectionsClient.stopDiscovery()
        if (_state.value is ConnectionState.Discovering) {
            _state.value = ConnectionState.Idle
        }
    }

    override fun disconnect() {
        connectionsClient.stopAllEndpoints()
        hasAcceptedConnection = false
        discoveryJob?.cancel()
        pendingEndpoints.clear()
        _state.value = ConnectionState.Idle
    }

    override suspend fun send(msg: WireMessage): Result<Unit> {
        val bytes = WireMessage.encode(msg)
        if (bytes.size > ConnectionsClient.MAX_BYTES_DATA_SIZE) {
            return Result.failure(IllegalArgumentException("Payload size exceeds MAX_BYTES_DATA_SIZE (${bytes.size} > ${ConnectionsClient.MAX_BYTES_DATA_SIZE})"))
        }

        val currentState = state.value
        if (currentState !is ConnectionState.Connected) {
            return Result.failure(IllegalStateException("Not connected"))
        }

        return try {
            connectionsClient.sendPayload(currentState.endpointId, Payload.fromBytes(bytes)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (info.serviceId == SERVICE_ID && info.endpointName == activePayload?.hostName) {
                if (!pendingEndpoints.contains(endpointId)) {
                    pendingEndpoints.add(endpointId)
                    if (_state.value is ConnectionState.Discovering) {
                        connectToNextEndpoint()
                    }
                }
            }
        }

        override fun onEndpointLost(endpointId: String) {
            pendingEndpoints.remove(endpointId)
        }
    }

    private fun connectToNextEndpoint() {
        if (pendingEndpoints.isEmpty()) return
        val endpointId = pendingEndpoints.first()
        val code = activePayload?.code ?: return

        _state.value = ConnectionState.Connecting
        connectionsClient.requestConnection(
            code,
            endpointId,
            connectionLifecycleCallback
        ).addOnFailureListener { e ->
            pendingEndpoints.remove(endpointId)
            if (pendingEndpoints.isNotEmpty()) {
                connectToNextEndpoint()
            } else {
                _state.value = ConnectionState.Error(-1, "Fallo al solicitar conexión: ${e.localizedMessage}")
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            if (_state.value is ConnectionState.Advertising || _state.value is ConnectionState.Connecting) {
                if (_state.value is ConnectionState.Advertising) {
                    pendingRemoteName = connectionInfo.endpointName
                    val receivedCodeBytes = connectionInfo.endpointName.toByteArray(Charsets.UTF_8)
                    val expectedCodeBytes = (_state.value as? ConnectionState.Advertising)?.code?.toByteArray(Charsets.UTF_8) ?: byteArrayOf()

                    val isCodeValid = expectedCodeBytes.isNotEmpty() &&
                            MessageDigest.isEqual(receivedCodeBytes, expectedCodeBytes)

                    if (!isCodeValid || hasAcceptedConnection) {
                        connectionsClient.rejectConnection(endpointId)
                    } else {
                        hasAcceptedConnection = true
                        _state.value = ConnectionState.Connecting
                        connectionsClient.acceptConnection(endpointId, payloadCallback)
                    }
                } else {
                    _state.value = ConnectionState.Connecting
                    connectionsClient.acceptConnection(endpointId, payloadCallback)
                }
            }
        }

        override fun onConnectionResult(endpointId: String, resolution: ConnectionResolution) {
            when (resolution.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    stopAdvertising()
                    stopDiscovery()
                    val remoteName = if (pendingRemoteName.isNotBlank()) pendingRemoteName else (activePayload?.hostName ?: "Host")
                    _state.value = ConnectionState.Connected(endpointId, remoteName)
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    pendingEndpoints.remove(endpointId)
                    if (pendingEndpoints.isNotEmpty()) {
                        connectToNextEndpoint()
                    } else {
                        hasAcceptedConnection = false
                        _state.value = ConnectionState.Error(
                            resolution.status.statusCode,
                            "Conexión rechazada por el anfitrión (código incorrecto)"
                        )
                    }
                }
                else -> {
                    hasAcceptedConnection = false
                    _state.value = ConnectionState.Error(
                        resolution.status.statusCode,
                        mapStatusCodeToMessage(resolution.status.statusCode)
                    )
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            hasAcceptedConnection = false
            _state.value = ConnectionState.Disconnected("Conexión finalizada con el endpoint $endpointId")
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                payload.asBytes()?.let { bytes ->
                    WireMessage.decode(bytes)?.let { msg ->
                        _incoming.tryEmit(msg)
                    }
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            Log.d(TAG, "Payload transfer update: endpoint=$endpointId, status=${update.status}, total=${update.totalBytes}, transferred=${update.bytesTransferred}")
        }
    }

    private fun mapStatusCodeToMessage(statusCode: Int): String {
        return when (statusCode) {
            ConnectionsStatusCodes.STATUS_OK -> "Conexión exitosa"
            ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> "Conexión rechazada por el par"
            ConnectionsStatusCodes.STATUS_ERROR -> "Error general en la conexión"
            ConnectionsStatusCodes.STATUS_OUT_OF_ORDER_API_CALL -> "Llamada API fuera de orden"
            ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING -> "El dispositivo ya está anunciándose"
            ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING -> "El dispositivo ya está buscando"
            else -> "Error desconocido de Nearby ($statusCode)"
        }
    }
}

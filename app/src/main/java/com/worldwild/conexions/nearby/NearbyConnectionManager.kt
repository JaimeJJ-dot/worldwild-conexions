package com.worldwild.conexions.nearby

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.worldwild.conexions.data.model.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.MessageDigest

class NearbyConnectionManager(context: Context) {

    companion object {
        const val SERVICE_ID = "com.worldwild.conexions"
    }

    private val connectionsClient: ConnectionsClient = Nearby.getConnectionsClient(context)

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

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

    fun disconnect() {
        connectionsClient.stopAllEndpoints()
        hasAcceptedConnection = false
        discoveryJob?.cancel()
        pendingEndpoints.clear()
        _state.value = ConnectionState.Idle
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
            // TODO: Handle incoming binary/stream payloads in future chat phase
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // TODO: Handle transfer updates in future chat phase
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

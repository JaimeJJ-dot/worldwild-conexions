package com.worldwild.conexions.nearby

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.worldwild.conexions.data.model.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    fun disconnect() {
        connectionsClient.stopAllEndpoints()
        hasAcceptedConnection = false
        _state.value = ConnectionState.Idle
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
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
        }

        override fun onConnectionResult(endpointId: String, resolution: ConnectionResolution) {
            when (resolution.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    stopAdvertising()
                    _state.value = ConnectionState.Connected(endpointId, pendingRemoteName.ifBlank { "Peer" })
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    hasAcceptedConnection = false
                    _state.value = ConnectionState.Error(
                        resolution.status.statusCode,
                        mapStatusCodeToMessage(resolution.status.statusCode)
                    )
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

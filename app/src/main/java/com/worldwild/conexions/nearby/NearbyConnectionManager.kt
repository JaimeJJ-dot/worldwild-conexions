package com.worldwild.conexions.nearby

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.worldwild.conexions.data.model.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NearbyConnectionManager(context: Context) {

    companion object {
        const val SERVICE_ID = "com.worldwild.conexions"
    }

    private val connectionsClient: ConnectionsClient = Nearby.getConnectionsClient(context)

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    fun startAdvertising(code: String) {
        // TODO: Implement actual advertising logic with Nearby Connections
    }

    fun startDiscovery(code: String) {
        // TODO: Implement actual discovery logic with Nearby Connections
    }

    fun disconnect() {
        // TODO: Implement actual disconnection logic with Nearby Connections
        _state.value = ConnectionState.Idle
    }
}

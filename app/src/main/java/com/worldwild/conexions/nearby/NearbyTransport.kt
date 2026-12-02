package com.worldwild.conexions.nearby

import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.model.WireMessage
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface NearbyTransport {
    val state: StateFlow<ConnectionState>
    val incoming: SharedFlow<WireMessage>
    suspend fun send(msg: WireMessage): Result<Unit>
    fun disconnect()
}

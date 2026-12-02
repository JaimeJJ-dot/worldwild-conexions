package com.worldwild.conexions.data.model

sealed interface ConnectionState {
    object Idle : ConnectionState
    data class Advertising(val code: String) : ConnectionState
    object Discovering : ConnectionState
    object Connecting : ConnectionState
    data class Connected(val endpointId: String, val remoteName: String) : ConnectionState
    data class Disconnected(val reason: String) : ConnectionState
    data class Error(val statusCode: Int, val message: String) : ConnectionState
}

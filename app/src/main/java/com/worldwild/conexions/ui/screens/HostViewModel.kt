package com.worldwild.conexions.ui.screens

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.preferences.UserPreferences
import com.worldwild.conexions.data.repository.HandshakeCoordinator
import com.worldwild.conexions.data.repository.HandshakeState
import com.worldwild.conexions.nearby.NearbyConnectionManager
import com.worldwild.conexions.nearby.PairingCode
import com.worldwild.conexions.ui.components.encodeQr
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HostUiState(
    val code: String = "",
    val qrBitmap: ImageBitmap? = null,
    val connectionState: ConnectionState = ConnectionState.Idle,
    val errorMessage: String? = null,
    val isExpired: Boolean = false,
    val handshakeState: HandshakeState = HandshakeState.Pending,
    val localLanguage: String = "en"
)

class HostViewModel(
    private val userPreferences: UserPreferences,
    private val nearbyConnectionManager: NearbyConnectionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HostUiState())
    val uiState: StateFlow<HostUiState> = _uiState.asStateFlow()

    val connectionState: StateFlow<ConnectionState> = nearbyConnectionManager.state

    private var expirationJob: Job? = null
    private var currentDisplayName = "Host"
    private var handshakeCoordinator: HandshakeCoordinator? = null

    init {
        startHostingSession()
        viewModelScope.launch {
            connectionState.collect { state ->
                if (state is ConnectionState.Connected) {
                    val localLang = userPreferences.nativeLanguage.first() ?: "en"
                    val displayName = userPreferences.displayName.first().ifBlank { "Host" }
                    _uiState.update { it.copy(localLanguage = localLang) }

                    val coordinator = HandshakeCoordinator(
                        transport = nearbyConnectionManager,
                        localDisplayName = displayName,
                        localNativeLanguage = localLang,
                        scope = viewModelScope
                    )
                    handshakeCoordinator = coordinator
                    coordinator.state.collect { hState ->
                        _uiState.update { it.copy(handshakeState = hState) }
                    }
                }
            }
        }
    }

    fun startHostingSession() {
        viewModelScope.launch {
            currentDisplayName = userPreferences.displayName.first().ifBlank { "Host" }
            generateAndStartAdvertising()
        }
    }

    private fun generateAndStartAdvertising() {
        expirationJob?.cancel()

        val newCode = PairingCode.generate()
        val payload = PairingCode.buildPayload(newCode, currentDisplayName)
        val qrBitmap = encodeQr(payload, 600)

        _uiState.update {
            it.copy(
                code = newCode,
                qrBitmap = qrBitmap,
                connectionState = ConnectionState.Idle,
                errorMessage = null,
                isExpired = false,
                handshakeState = HandshakeState.Pending
            )
        }

        nearbyConnectionManager.startAdvertising(newCode, currentDisplayName)

        expirationJob = viewModelScope.launch {
            delay(5 * 60 * 1000L)
            _uiState.update { it.copy(isExpired = true) }
            nearbyConnectionManager.stopAdvertising()
        }
    }

    fun regenerateCode() {
        nearbyConnectionManager.stopAdvertising()
        generateAndStartAdvertising()
    }

    fun cancelAdvertising() {
        expirationJob?.cancel()
        handshakeCoordinator?.stop()
        nearbyConnectionManager.stopAdvertising()
    }

    override fun onCleared() {
        super.onCleared()
        expirationJob?.cancel()
        handshakeCoordinator?.stop()
        if (connectionState.value !is ConnectionState.Connected) {
            nearbyConnectionManager.stopAdvertising()
        }
    }
}

class HostViewModelFactory(
    private val userPreferences: UserPreferences,
    private val nearbyConnectionManager: NearbyConnectionManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HostViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HostViewModel(userPreferences, nearbyConnectionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

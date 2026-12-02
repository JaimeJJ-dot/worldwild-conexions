package com.worldwild.conexions.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.preferences.UserPreferences
import com.worldwild.conexions.data.repository.HandshakeCoordinator
import com.worldwild.conexions.data.repository.HandshakeState
import com.worldwild.conexions.nearby.NearbyConnectionManager
import com.worldwild.conexions.nearby.PairingCode
import com.worldwild.conexions.nearby.PairingPayload
import com.worldwild.conexions.nearby.QrScanner
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface JoinScanState {
    object Idle : JoinScanState
    object Scanning : JoinScanState
    object InvalidQr : JoinScanState
    object Discovering : JoinScanState
    object Connecting : JoinScanState
    object Connected : JoinScanState
    data class Error(val message: String) : JoinScanState
}

data class JoinUiState(
    val scanState: JoinScanState = JoinScanState.Idle,
    val hostName: String? = null,
    val errorMessage: String? = null,
    val handshakeState: HandshakeState = HandshakeState.Pending,
    val localLanguage: String = "en"
)

class JoinViewModel(
    private val userPreferences: UserPreferences,
    private val nearbyConnectionManager: NearbyConnectionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(JoinUiState())
    val uiState: StateFlow<JoinUiState> = _uiState.asStateFlow()

    val connectionState: StateFlow<ConnectionState> = nearbyConnectionManager.state

    private var activePayload: PairingPayload? = null
    private var handshakeCoordinator: HandshakeCoordinator? = null

    init {
        viewModelScope.launch {
            connectionState.collect { state ->
                when (state) {
                    is ConnectionState.Discovering -> {
                        _uiState.update { it.copy(scanState = JoinScanState.Discovering) }
                    }
                    is ConnectionState.Connecting -> {
                        _uiState.update { it.copy(scanState = JoinScanState.Connecting) }
                    }
                    is ConnectionState.Connected -> {
                        _uiState.update { it.copy(scanState = JoinScanState.Connected) }
                        val localLang = userPreferences.nativeLanguage.first() ?: "en"
                        val displayName = userPreferences.displayName.first().ifBlank { "Guest" }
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
                    is ConnectionState.Error -> {
                        _uiState.update { it.copy(scanState = JoinScanState.Error(state.message), errorMessage = state.message) }
                    }
                    is ConnectionState.Disconnected -> {
                        _uiState.update { it.copy(scanState = JoinScanState.Error(state.reason), errorMessage = state.reason) }
                    }
                    else -> {}
                }
            }
        }
    }

    fun startScan(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(scanState = JoinScanState.Scanning, errorMessage = null) }
            val raw = QrScanner.scanQr(context)
            if (raw == null) {
                _uiState.update { it.copy(scanState = JoinScanState.Idle) }
                return@launch
            }

            val payload = PairingCode.parse(raw)
            if (payload == null) {
                _uiState.update { it.copy(scanState = JoinScanState.InvalidQr, errorMessage = "Este QR no es de esta app") }
                return@launch
            }

            activePayload = payload
            _uiState.update { it.copy(hostName = payload.hostName, scanState = JoinScanState.Discovering) }
            nearbyConnectionManager.startDiscovery(payload, viewModelScope)
        }
    }

    fun retryConnection() {
        val payload = activePayload
        if (payload != null) {
            _uiState.update { it.copy(scanState = JoinScanState.Discovering, errorMessage = null) }
            nearbyConnectionManager.startDiscovery(payload, viewModelScope)
        }
    }

    fun cancelDiscovery() {
        handshakeCoordinator?.stop()
        nearbyConnectionManager.stopDiscovery()
        _uiState.update { it.copy(scanState = JoinScanState.Idle) }
    }

    override fun onCleared() {
        super.onCleared()
        handshakeCoordinator?.stop()
        if (connectionState.value !is ConnectionState.Connected) {
            nearbyConnectionManager.stopDiscovery()
        }
    }
}

class JoinViewModelFactory(
    private val userPreferences: UserPreferences,
    private val nearbyConnectionManager: NearbyConnectionManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(JoinViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return JoinViewModel(userPreferences, nearbyConnectionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

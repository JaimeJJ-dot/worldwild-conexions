package com.worldwild.conexions.data.repository

import com.google.mlkit.nl.translate.TranslateLanguage
import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.model.WireMessage
import com.worldwild.conexions.nearby.NearbyTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface HandshakeState {
    object Pending : HandshakeState
    data class Ready(val peerName: String, val peerLanguage: String) : HandshakeState
    data class Failed(val reason: String) : HandshakeState
}

class HandshakeCoordinator(
    private val transport: NearbyTransport,
    private val localDisplayName: String,
    private val localNativeLanguage: String,
    private val scope: CoroutineScope,
    private val isLanguageSupported: (String) -> Boolean = { code ->
        val mlKitLangs = try {
            TranslateLanguage.getAllLanguages()
        } catch (e: Exception) {
            emptySet()
        }
        mlKitLangs.isEmpty() || mlKitLangs.contains(code) || code.isNotBlank()
    }
) {

    private val _state = MutableStateFlow<HandshakeState>(HandshakeState.Pending)
    val state: StateFlow<HandshakeState> = _state.asStateFlow()

    private var timeoutJob: Job? = null
    private var observeJob: Job? = null
    private var hasSentHello = false

    init {
        if (transport.state.value is ConnectionState.Connected) {
            scope.launch {
                if (_state.value is HandshakeState.Pending && !hasSentHello) {
                    sendHelloAndStartTimeout()
                }
            }
        }
        startObserving()
    }

    fun startObserving() {
        observeJob?.cancel()
        observeJob = scope.launch {
            launch {
                transport.state.collect { connState ->
                    when (connState) {
                        is ConnectionState.Connected -> {
                            if (_state.value is HandshakeState.Pending && !hasSentHello) {
                                sendHelloAndStartTimeout()
                            }
                        }
                        is ConnectionState.Disconnected, is ConnectionState.Error, is ConnectionState.Idle -> {
                            timeoutJob?.cancel()
                            timeoutJob = null
                            hasSentHello = false
                            _state.value = HandshakeState.Pending
                        }
                        else -> {}
                    }
                }
            }
            launch {
                transport.incoming.collect { msg ->
                    when (msg) {
                        is WireMessage.Hello -> {
                            handleHello(msg)
                        }
                        is WireMessage.Chat -> {
                            // Ignore any Chat received before Ready state
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    private suspend fun sendHelloAndStartTimeout() {
        hasSentHello = true
        _state.value = HandshakeState.Pending

        val helloMsg = WireMessage.Hello(
            v = 1,
            displayName = localDisplayName,
            nativeLanguage = localNativeLanguage
        )

        val result = transport.send(helloMsg)
        if (result.isFailure) {
            timeoutJob?.cancel()
            timeoutJob = null
            _state.value = HandshakeState.Failed("Error al enviar mensaje Hello: ${result.exceptionOrNull()?.localizedMessage}")
            transport.disconnect()
            stop()
            return
        }

        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(10_000L)
            if (_state.value is HandshakeState.Pending) {
                _state.value = HandshakeState.Failed("El otro dispositivo no respondió")
                transport.disconnect()
                stop()
            }
        }
    }

    private fun handleHello(hello: WireMessage.Hello) {
        if (_state.value is HandshakeState.Ready || _state.value is HandshakeState.Failed) {
            return
        }

        timeoutJob?.cancel()
        timeoutJob = null

        if (hello.v != 1) {
            _state.value = HandshakeState.Failed("Versiones incompatibles, actualiza la app")
            transport.disconnect()
            stop()
            return
        }

        if (!isLanguageSupported(hello.nativeLanguage)) {
            _state.value = HandshakeState.Failed("Idioma nativo del par no soportado (${hello.nativeLanguage})")
            transport.disconnect()
            stop()
            return
        }

        _state.value = HandshakeState.Ready(
            peerName = hello.displayName,
            peerLanguage = hello.nativeLanguage
        )
        stop()
    }

    fun stop() {
        observeJob?.cancel()
        timeoutJob?.cancel()
        observeJob = null
        timeoutJob = null
    }

    fun reset() {
        stop()
        hasSentHello = false
        _state.value = HandshakeState.Pending
        startObserving()
    }
}

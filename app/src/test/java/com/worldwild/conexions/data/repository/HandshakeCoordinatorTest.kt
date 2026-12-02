package com.worldwild.conexions.data.repository

import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.model.WireMessage
import com.worldwild.conexions.nearby.NearbyTransport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class FakeNearbyTransport : NearbyTransport {
    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _incoming = MutableSharedFlow<WireMessage>(replay = 10, extraBufferCapacity = 64)
    override val incoming: SharedFlow<WireMessage> = _incoming.asSharedFlow()

    val sentMessages = mutableListOf<WireMessage>()
    var disconnectedCalled = false

    fun setState(newState: ConnectionState) {
        _state.value = newState
    }

    fun emitIncoming(msg: WireMessage) {
        _incoming.tryEmit(msg)
    }

    override suspend fun send(msg: WireMessage): Result<Unit> {
        sentMessages.add(msg)
        return Result.success(Unit)
    }

    override fun disconnect() {
        disconnectedCalled = true
        _state.value = ConnectionState.Disconnected("Test disconnect")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HandshakeCoordinatorTest {

    private var coordinator: HandshakeCoordinator? = null

    @After
    fun tearDown() {
        coordinator?.stop()
    }

    @Test
    fun testHandshakeSuccess() = runTest {
        val transport = FakeNearbyTransport()
        coordinator = HandshakeCoordinator(
            transport = transport,
            localDisplayName = "Alice",
            localNativeLanguage = "es",
            scope = this
        )

        transport.setState(ConnectionState.Connected("endpoint1", "Bob"))
        runCurrent()

        assertEquals(1, transport.sentMessages.size)
        val sentHello = transport.sentMessages[0] as WireMessage.Hello
        assertEquals("Alice", sentHello.displayName)
        assertEquals("es", sentHello.nativeLanguage)

        transport.emitIncoming(WireMessage.Hello(v = 1, displayName = "Bob", nativeLanguage = "en"))
        runCurrent()

        val state = coordinator!!.state.value
        assertTrue(state is HandshakeState.Ready)
        val ready = state as HandshakeState.Ready
        assertEquals("Bob", ready.peerName)
        assertEquals("en", ready.peerLanguage)
        assertFalse(transport.disconnectedCalled)
    }

    @Test
    fun testHandshakeTimeout() = runTest {
        val transport = FakeNearbyTransport()
        coordinator = HandshakeCoordinator(
            transport = transport,
            localDisplayName = "Alice",
            localNativeLanguage = "es",
            scope = this
        )

        transport.setState(ConnectionState.Connected("endpoint1", "Bob"))
        runCurrent()

        advanceTimeBy(10_001L)
        runCurrent()

        val state = coordinator!!.state.value
        assertTrue(state is HandshakeState.Failed)
        assertEquals("El otro dispositivo no respondió", (state as HandshakeState.Failed).reason)
        assertTrue(transport.disconnectedCalled)
    }

    @Test
    fun testHandshakeInvalidLanguage() = runTest {
        val transport = FakeNearbyTransport()
        coordinator = HandshakeCoordinator(
            transport = transport,
            localDisplayName = "Alice",
            localNativeLanguage = "es",
            scope = this,
            isLanguageSupported = { code -> code in listOf("en", "es") }
        )

        transport.setState(ConnectionState.Connected("endpoint1", "Bob"))
        runCurrent()

        transport.emitIncoming(WireMessage.Hello(v = 1, displayName = "Bob", nativeLanguage = "invalid_lang"))
        runCurrent()

        val state = coordinator!!.state.value
        assertTrue(state is HandshakeState.Failed)
        assertTrue((state as HandshakeState.Failed).reason.contains("Idioma nativo del par no soportado"))
        assertTrue(transport.disconnectedCalled)
    }

    @Test
    fun testHandshakeIncompatibleVersion() = runTest {
        val transport = FakeNearbyTransport()
        coordinator = HandshakeCoordinator(
            transport = transport,
            localDisplayName = "Alice",
            localNativeLanguage = "es",
            scope = this
        )

        transport.setState(ConnectionState.Connected("endpoint1", "Bob"))
        runCurrent()

        transport.emitIncoming(WireMessage.Hello(v = 2, displayName = "Bob", nativeLanguage = "en"))
        runCurrent()

        val state = coordinator!!.state.value
        assertTrue(state is HandshakeState.Failed)
        assertEquals("Versiones incompatibles, actualiza la app", (state as HandshakeState.Failed).reason)
        assertTrue(transport.disconnectedCalled)
    }
}

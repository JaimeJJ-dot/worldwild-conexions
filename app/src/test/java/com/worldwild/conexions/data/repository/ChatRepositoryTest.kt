package com.worldwild.conexions.data.repository

import com.worldwild.conexions.data.model.MessageStatus
import com.worldwild.conexions.data.model.TranslationStatus
import com.worldwild.conexions.data.model.WireMessage
import com.worldwild.conexions.translation.TranslationService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class FakeTranslationService : TranslationService {
    var shouldFail = false
    override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (shouldFail) return Result.failure(Exception("Translation failed"))
        return Result.success("Translated: $text")
    }
    override suspend fun shutdown() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatRepositoryTest {

    private var repository: ChatRepository? = null

    @After
    fun tearDown() {
        repository?.stop()
    }

    @Test
    fun testSendMessage() = runTest {
        val transport = FakeNearbyTransport()
        val translationService = FakeTranslationService()
        val repo = ChatRepository(
            transport = transport,
            translationService = translationService,
            localLanguage = "es",
            peerLanguage = "en",
            peerName = "Bob",
            scope = this
        )
        repository = repo
        runCurrent()

        repo.sendMessage("Hola mundo")
        advanceUntilIdle()

        val messages = repo.messages.value
        assertEquals(1, messages.size)
        assertEquals("Hola mundo", messages[0].text)
        assertTrue(messages[0].isMine)
        assertEquals(MessageStatus.Sent, messages[0].status)
        repo.stop()
    }

    @Test
    fun testReceiveAckDelivered() = runTest {
        val transport = FakeNearbyTransport()
        val translationService = FakeTranslationService()
        val repo = ChatRepository(
            transport = transport,
            translationService = translationService,
            localLanguage = "es",
            peerLanguage = "en",
            peerName = "Bob",
            scope = this
        )
        repository = repo
        runCurrent()

        repo.sendMessage("Hola")
        advanceUntilIdle()
        val msgId = repo.messages.value[0].id

        transport.emitIncoming(WireMessage.Ack(v = 1, id = msgId))
        advanceUntilIdle()

        assertEquals(MessageStatus.Delivered, repo.messages.value[0].status)
        repo.stop()
    }

    @Test
    fun testReceiveChatWithTranslation() = runTest {
        val transport = FakeNearbyTransport()
        val translationService = FakeTranslationService()
        val repo = ChatRepository(
            transport = transport,
            translationService = translationService,
            localLanguage = "es",
            peerLanguage = "en",
            peerName = "Bob",
            scope = this
        )
        repository = repo
        runCurrent()

        val chatMsg = WireMessage.Chat(v = 1, id = "msg-1", text = "Hello", sourceLanguage = "en", sentAtMillis = 100L)
        transport.emitIncoming(chatMsg)
        advanceUntilIdle()

        val messages = repo.messages.value
        assertEquals(1, messages.size)
        assertEquals("Hello", messages[0].text)
        assertEquals(TranslationStatus.Done, messages[0].translationStatus)
        assertEquals("Translated: Hello", messages[0].translatedText)
        assertFalse(messages[0].isMine)
        repo.stop()
    }

    @Test
    fun testReceiveChatSameLanguageNotNeeded() = runTest {
        val transport = FakeNearbyTransport()
        val translationService = FakeTranslationService()
        val repo = ChatRepository(
            transport = transport,
            translationService = translationService,
            localLanguage = "es",
            peerLanguage = "es",
            peerName = "Bob",
            scope = this
        )
        repository = repo
        runCurrent()

        val chatMsg = WireMessage.Chat(v = 1, id = "msg-2", text = "Hola amigo", sourceLanguage = "es", sentAtMillis = 100L)
        transport.emitIncoming(chatMsg)
        advanceUntilIdle()

        val messages = repo.messages.value
        assertEquals(1, messages.size)
        assertEquals(TranslationStatus.NotNeeded, messages[0].translationStatus)
        assertEquals("Hola amigo", messages[0].text)
        repo.stop()
    }

    @Test
    fun testReceiveByeDisconnects() = runTest {
        val transport = FakeNearbyTransport()
        val translationService = FakeTranslationService()
        val repo = ChatRepository(
            transport = transport,
            translationService = translationService,
            localLanguage = "es",
            peerLanguage = "en",
            peerName = "Bob",
            scope = this
        )
        repository = repo
        runCurrent()

        assertTrue(repo.isConnected.value)
        transport.emitIncoming(WireMessage.Bye(v = 1))
        advanceUntilIdle()

        assertFalse(repo.isConnected.value)
        assertEquals("Se desconectó Bob", repo.systemMessage.value)
        repo.stop()
    }
}

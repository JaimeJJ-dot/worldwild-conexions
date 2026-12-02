package com.worldwild.conexions.data.repository

import com.worldwild.conexions.data.model.ChatMessage
import com.worldwild.conexions.data.model.MessageStatus
import com.worldwild.conexions.data.model.TranslationStatus
import com.worldwild.conexions.data.model.WireMessage
import com.worldwild.conexions.nearby.NearbyTransport
import com.worldwild.conexions.translation.TranslationService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ChatRepository(
    private val transport: NearbyTransport,
    private val translationService: TranslationService,
    private val localLanguage: String,
    private val peerLanguage: String,
    private val peerName: String,
    private val scope: CoroutineScope
) {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isConnected = MutableStateFlow(true)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _systemMessage = MutableStateFlow<String?>(null)
    val systemMessage: StateFlow<String?> = _systemMessage.asStateFlow()

    private val processingMutex = Mutex()
    private var observeJob: Job? = null

    init {
        startObserving()
    }

    private fun startObserving() {
        observeJob?.cancel()
        observeJob = scope.launch {
            launch {
                transport.incoming.collect { msg ->
                    processingMutex.withLock {
                        handleIncomingMessage(msg)
                    }
                }
            }

            launch {
                transport.state.collect { state ->
                    when (state) {
                        is com.worldwild.conexions.data.model.ConnectionState.Disconnected,
                        is com.worldwild.conexions.data.model.ConnectionState.Error -> {
                            if (_isConnected.value) {
                                _isConnected.value = false
                                _systemMessage.value = "Se desconectó $peerName"
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    private suspend fun handleIncomingMessage(msg: WireMessage) {
        when (msg) {
            is WireMessage.Chat -> {
                if (_messages.value.any { it.id == msg.id }) return

                scope.launch {
                    transport.send(WireMessage.Ack(v = 1, id = msg.id))
                }

                val needTranslation = msg.sourceLanguage != localLanguage
                val translationStatus = if (needTranslation) TranslationStatus.Pending else TranslationStatus.NotNeeded

                val newMsg = ChatMessage(
                    id = msg.id,
                    text = msg.text,
                    translatedText = if (needTranslation) null else msg.text,
                    sourceLanguage = msg.sourceLanguage,
                    isMine = false,
                    sentAtMillis = msg.sentAtMillis,
                    status = MessageStatus.Delivered,
                    translationStatus = translationStatus
                )

                addOrUpdateMessage(newMsg)

                if (needTranslation) {
                    translateMessage(msg.id, msg.text, msg.sourceLanguage, localLanguage)
                }
            }
            is WireMessage.Ack -> {
                _messages.update { list ->
                    list.map {
                        if (it.id == msg.id && it.isMine) {
                            it.copy(status = MessageStatus.Delivered)
                        } else {
                            it
                        }
                    }
                }
            }
            is WireMessage.Bye -> {
                _isConnected.value = false
                _systemMessage.value = "Se desconectó $peerName"
            }
            else -> {}
        }
    }

    private suspend fun translateMessage(id: String, text: String, from: String, to: String) {
        val result = translationService.translate(text, from, to)
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == id) {
                    if (result.isSuccess) {
                        msg.copy(
                            translatedText = result.getOrNull(),
                            translationStatus = TranslationStatus.Done
                        )
                    } else {
                        msg.copy(
                            translationStatus = TranslationStatus.Failed
                        )
                    }
                } else {
                    msg
                }
            }
        }
    }

    suspend fun retryTranslation(messageId: String) {
        val msg = _messages.value.find { it.id == messageId } ?: return
        if (msg.translationStatus == TranslationStatus.Failed) {
            _messages.update { list ->
                list.map { if (it.id == messageId) it.copy(translationStatus = TranslationStatus.Pending) else it }
            }
            translateMessage(msg.id, msg.text, msg.sourceLanguage, localLanguage)
        }
    }

    suspend fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank() || trimmed.length > 1000 || !_isConnected.value) return

        val msgId = java.util.UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val chatMessage = ChatMessage(
            id = msgId,
            text = trimmed,
            translatedText = trimmed,
            sourceLanguage = localLanguage,
            isMine = true,
            sentAtMillis = now,
            status = MessageStatus.Sending,
            translationStatus = TranslationStatus.NotNeeded
        )

        addOrUpdateMessage(chatMessage)

        val wireChat = WireMessage.Chat(
            v = 1,
            id = msgId,
            text = trimmed,
            sourceLanguage = localLanguage,
            sentAtMillis = now
        )

        val result = transport.send(wireChat)
        _messages.update { list ->
            list.map {
                if (it.id == msgId) {
                    it.copy(status = if (result.isSuccess) MessageStatus.Sent else MessageStatus.Failed)
                } else {
                    it
                }
            }
        }
    }

    suspend fun sendByeAndDisconnect() {
        try {
            transport.send(WireMessage.Bye(v = 1))
        } catch (_: Exception) {}
        transport.disconnect()
        stop()
    }

    fun stop() {
        observeJob?.cancel()
        observeJob = null
    }

    private fun addOrUpdateMessage(msg: ChatMessage) {
        _messages.update { list ->
            val updated = list + msg
            updated.sortedWith(compareBy<ChatMessage> { it.sentAtMillis }.thenBy { it.arrivalOrder })
        }
    }
}

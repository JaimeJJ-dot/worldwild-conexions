package com.worldwild.conexions.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.worldwild.conexions.data.model.ChatMessage
import com.worldwild.conexions.data.repository.ChatRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChatViewModel(
    private val chatRepository: ChatRepository,
    val peerName: String,
    val localLanguage: String,
    val peerLanguage: String,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val messages: StateFlow<List<ChatMessage>> = chatRepository.messages
    val isConnected: StateFlow<Boolean> = chatRepository.isConnected
    val systemMessage: StateFlow<String?> = chatRepository.systemMessage

    private val _showOriginals = MutableStateFlow(savedStateHandle.get<Boolean>("show_originals") ?: false)
    val showOriginals: StateFlow<Boolean> = _showOriginals.asStateFlow()

    fun sendMessage(text: String) {
        viewModelScope.launch {
            chatRepository.sendMessage(text)
        }
    }

    fun retryTranslation(messageId: String) {
        viewModelScope.launch {
            chatRepository.retryTranslation(messageId)
        }
    }

    fun toggleShowOriginals() {
        val next = !_showOriginals.value
        _showOriginals.value = next
        savedStateHandle["show_originals"] = next
    }

    fun disconnectAndLeave(onLeft: () -> Unit) {
        viewModelScope.launch {
            chatRepository.sendByeAndDisconnect()
            onLeft()
        }
    }
}

class ChatViewModelFactory(
    private val chatRepository: ChatRepository,
    private val peerName: String,
    private val localLanguage: String,
    private val peerLanguage: String,
    private val savedStateHandle: SavedStateHandle
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatViewModel(chatRepository, peerName, localLanguage, peerLanguage, savedStateHandle) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

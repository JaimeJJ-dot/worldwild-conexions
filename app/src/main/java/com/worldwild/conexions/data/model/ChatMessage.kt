package com.worldwild.conexions.data.model

enum class MessageStatus {
    Sending,
    Sent,
    Delivered,
    Failed
}

enum class TranslationStatus {
    NotNeeded,
    Pending,
    Done,
    Failed
}

data class ChatMessage(
    val id: String,
    val text: String,
    val translatedText: String? = null,
    val sourceLanguage: String,
    val isMine: Boolean,
    val sentAtMillis: Long,
    val status: MessageStatus = MessageStatus.Sending,
    val translationStatus: TranslationStatus = TranslationStatus.NotNeeded,
    val arrivalOrder: Long = System.nanoTime()
)

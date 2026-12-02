package com.worldwild.conexions.translation

import kotlinx.coroutines.flow.StateFlow

sealed interface ModelDownloadState {
    object Idle : ModelDownloadState
    object Downloading : ModelDownloadState
    object Done : ModelDownloadState
    data class Failed(val reason: String) : ModelDownloadState
}

interface ModelManager {
    val downloadStates: StateFlow<Map<String, ModelDownloadState>>
    suspend fun isDownloaded(lang: String): Boolean
    suspend fun download(lang: String, requireWifi: Boolean = false): Result<Unit>
    suspend fun delete(lang: String): Result<Unit>
    suspend fun downloadedLanguages(): Set<String>
}

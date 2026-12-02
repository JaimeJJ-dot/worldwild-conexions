package com.worldwild.conexions.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await

class TranslationModelManager : ModelManager {

    private val remoteModelManager = RemoteModelManager.getInstance()

    private val _downloadStates = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    override val downloadStates: StateFlow<Map<String, ModelDownloadState>> = _downloadStates.asStateFlow()

    override suspend fun isDownloaded(lang: String): Boolean {
        return try {
            val model = TranslateRemoteModel.Builder(lang).build()
            remoteModelManager.isModelDownloaded(model).await()
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun download(lang: String, requireWifi: Boolean): Result<Unit> {
        _downloadStates.update { it + (lang to ModelDownloadState.Downloading) }
        return try {
            val model = TranslateRemoteModel.Builder(lang).build()
            val conditionsBuilder = DownloadConditions.Builder()
            if (requireWifi) {
                conditionsBuilder.requireWifi()
            }
            val conditions = conditionsBuilder.build()
            remoteModelManager.download(model, conditions).await()
            _downloadStates.update { it + (lang to ModelDownloadState.Done) }
            Result.success(Unit)
        } catch (e: Exception) {
            val errorMsg = mapErrorToSpanish(e)
            _downloadStates.update { it + (lang to ModelDownloadState.Failed(errorMsg)) }
            Result.failure(Exception(errorMsg, e))
        }
    }

    override suspend fun delete(lang: String): Result<Unit> {
        return try {
            val model = TranslateRemoteModel.Builder(lang).build()
            remoteModelManager.deleteDownloadedModel(model).await()
            _downloadStates.update { it - lang }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapErrorToSpanish(e), e))
        }
    }

    override suspend fun downloadedLanguages(): Set<String> {
        return try {
            val downloadedModels = remoteModelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
            downloadedModels.map { it.language }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    private fun mapErrorToSpanish(e: Exception): String {
        val message = e.localizedMessage?.lowercase() ?: ""
        return when {
            message.contains("network") || message.contains("connection") || message.contains("internet") ->
                "Sin conexión a internet para descargar el modelo de traducción."
            message.contains("space") || message.contains("storage") || message.contains("disk") ->
                "Espacio de almacenamiento insuficiente en el dispositivo."
            message.contains("play services") || message.contains("google play") ->
                "Error de Google Play Services. Asegúrate de que esté actualizado."
            else -> "Error al descargar el modelo de traducción: ${e.localizedMessage}"
        }
    }
}

package com.worldwild.conexions.translation

import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.LinkedHashMap

sealed class TranslationError(message: String) : Exception(message) {
    data class ModelMissing(val lang: String) : TranslationError("Model missing for language: $lang")
    data class Timeout(val msg: String) : TranslationError(msg)
    data class General(val reason: String) : TranslationError(reason)
}

interface TranslationService {
    suspend fun translate(text: String, from: String, to: String): Result<String>
    suspend fun shutdown()
}

class DefaultTranslationService(
    private val modelManager: ModelManager,
    private val maxCacheSize: Int = 4
) : TranslationService {

    private val mutex = Mutex()
    private val translatorCache = object : LinkedHashMap<Pair<String, String>, Translator>(maxCacheSize + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<String, String>, Translator>): Boolean {
            if (size > maxCacheSize) {
                try {
                    eldest.value.close()
                } catch (_: Exception) {}
                return true
            }
            return false
        }
    }

    override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (text.isBlank() || from == to) {
            return Result.success(text)
        }

        if (!modelManager.isDownloaded(from)) {
            return Result.failure(TranslationError.ModelMissing(from))
        }
        if (!modelManager.isDownloaded(to)) {
            return Result.failure(TranslationError.ModelMissing(to))
        }
        if (from != "en" && to != "en") {
            if (!modelManager.isDownloaded("en")) {
                return Result.failure(TranslationError.ModelMissing("en"))
            }
        }

        return try {
            val translator = getOrCreateTranslator(from, to)
            val translated = withTimeout(10_000L) {
                translator.translate(text).await()
            }
            Result.success(translated)
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            Result.failure(TranslationError.Timeout("La traducción tardó demasiado tiempo (timeout de 10s)"))
        } catch (e: Exception) {
            Result.failure(TranslationError.General("Error al traducir: ${e.localizedMessage}"))
        }
    }

    private suspend fun getOrCreateTranslator(from: String, to: String): Translator = mutex.withLock {
        val key = Pair(from, to)
        translatorCache[key] ?: run {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(from)
                .setTargetLanguage(to)
                .build()
            val client = Translation.getClient(options)
            translatorCache[key] = client
            client
        }
    }

    override suspend fun shutdown() = mutex.withLock {
        for (translator in translatorCache.values) {
            try {
                translator.close()
            } catch (_: Exception) {}
        }
        translatorCache.clear()
    }
}

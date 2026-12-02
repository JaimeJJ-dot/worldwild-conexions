package com.worldwild.conexions.translation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class FakeModelManager(
    private val downloaded: MutableSet<String> = mutableSetOf()
) : ModelManager {
    private val _downloadStates = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    override val downloadStates: StateFlow<Map<String, ModelDownloadState>> = _downloadStates.asStateFlow()

    override suspend fun isDownloaded(lang: String): Boolean = downloaded.contains(lang)

    override suspend fun download(lang: String, requireWifi: Boolean): Result<Unit> {
        downloaded.add(lang)
        return Result.success(Unit)
    }

    override suspend fun delete(lang: String): Result<Unit> {
        downloaded.remove(lang)
        return Result.success(Unit)
    }

    override suspend fun downloadedLanguages(): Set<String> = downloaded.toSet()
}

class TranslationServiceTest {

    @Test
    fun testSameLanguageReturnsOriginalText() = runTest {
        val modelManager = FakeModelManager()
        val service = DefaultTranslationService(modelManager)

        val result = service.translate("Hello", "en", "en")
        assertTrue(result.isSuccess)
        assertEquals("Hello", result.getOrNull())
    }

    @Test
    fun testMissingModelFailsFast() = runTest {
        val modelManager = FakeModelManager(mutableSetOf("en")) // 'es' is missing
        val service = DefaultTranslationService(modelManager)

        val result = service.translate("Hello", "en", "es")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is TranslationError.ModelMissing)
        assertEquals("es", (result.exceptionOrNull() as TranslationError.ModelMissing).lang)
    }
}

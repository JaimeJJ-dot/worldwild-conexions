package com.worldwild.conexions.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.mlkit.nl.translate.TranslateLanguage
import com.worldwild.conexions.translation.ModelManager
import com.worldwild.conexions.translation.TranslationModelManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class LanguageItem(
    val code: String,
    val displayName: String,
    val isDownloaded: Boolean,
    val isDownloading: Boolean
)

data class LanguageManagerUiState(
    val languages: List<LanguageItem> = emptyList(),
    val statusMessage: String? = null
)

class LanguageManagerViewModel(
    private val modelManager: ModelManager = TranslationModelManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LanguageManagerUiState())
    val uiState: StateFlow<LanguageManagerUiState> = _uiState.asStateFlow()

    init {
        refreshLanguages()
    }

    fun refreshLanguages() {
        viewModelScope.launch {
            val allCodes = TranslateLanguage.getAllLanguages().toList().sorted()
            val downloadedSet = modelManager.downloadedLanguages()

            val items = allCodes.map { code ->
                LanguageItem(
                    code = code,
                    displayName = Locale.forLanguageTag(code).displayLanguage.replaceFirstChar { it.uppercase() },
                    isDownloaded = downloadedSet.contains(code),
                    isDownloading = false
                )
            }
            _uiState.update { it.copy(languages = items) }
        }
    }

    fun downloadLanguage(code: String) {
        viewModelScope.launch {
            updateDownloading(code, true)
            val result = modelManager.download(code, requireWifi = false)
            updateDownloading(code, false)
            refreshLanguages()
            _uiState.update {
                it.copy(
                    statusMessage = if (result.isSuccess) "Idioma $code descargado con éxito" else "Error al descargar $code"
                )
            }
        }
    }

    fun deleteLanguage(code: String) {
        viewModelScope.launch {
            val result = modelManager.delete(code)
            refreshLanguages()
            _uiState.update {
                it.copy(
                    statusMessage = if (result.isSuccess) "Idioma $code eliminado" else "Error al eliminar $code"
                )
            }
        }
    }

    private fun updateDownloading(code: String, downloading: Boolean) {
        _uiState.update { state ->
            state.copy(
                languages = state.languages.map {
                    if (it.code == code) it.copy(isDownloading = downloading) else it
                }
            )
        }
    }
}

class LanguageManagerViewModelFactory(
    private val modelManager: ModelManager = TranslationModelManager()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LanguageManagerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LanguageManagerViewModel(modelManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

package com.worldwild.conexions.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.mlkit.nl.translate.TranslateLanguage
import com.worldwild.conexions.data.preferences.UserPreferences
import com.worldwild.conexions.translation.ModelManager
import com.worldwild.conexions.translation.TranslationModelManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class HomeUiState(
    val displayName: String = "",
    val nativeLanguage: String = "en",
    val availableLanguages: List<String> = emptyList(),
    val downloadedLanguagesCount: Int = 0,
    val isNameValid: Boolean = false,
    val nameError: String? = null,
    val isReadyToProceed: Boolean = false,
    val isModelDownloaded: Boolean = false,
    val isDownloadingModel: Boolean = false,
    val modelDownloadStatusMessage: String? = null,
    val showLanguageSelector: Boolean = false,
    val showOfflineLanguagesSheet: Boolean = false
)

class HomeViewModel(
    private val userPreferences: UserPreferences,
    private val modelManager: ModelManager = TranslationModelManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        val allLangs = TranslateLanguage.getAllLanguages().toList().sorted()
        val systemLang = Locale.getDefault().language
        val defaultLang = if (allLangs.contains(systemLang)) systemLang else "en"

        viewModelScope.launch {
            val savedName = userPreferences.displayName.first()
            val savedLang = userPreferences.nativeLanguage.first() ?: defaultLang

            val nameValid = validateName(savedName)
            _uiState.update { state ->
                state.copy(
                    availableLanguages = allLangs,
                    nativeLanguage = savedLang,
                    displayName = savedName,
                    isNameValid = nameValid,
                    nameError = if (savedName.isBlank()) "El nombre no puede estar vacío" else null,
                    isReadyToProceed = nameValid && savedLang.isNotBlank()
                )
            }
            checkModelStatus(savedLang)
            refreshDownloadedCount()
        }
    }

    fun setDisplayName(name: String) {
        val trimmed = name.take(20)
        val isValid = validateName(trimmed)
        val error = when {
            trimmed.isBlank() -> "El nombre no puede estar vacío"
            trimmed.length > 20 -> "Máximo 20 caracteres"
            else -> null
        }

        _uiState.update { state ->
            state.copy(
                displayName = trimmed,
                isNameValid = isValid,
                nameError = error,
                isReadyToProceed = isValid && state.nativeLanguage.isNotBlank()
            )
        }
        viewModelScope.launch {
            userPreferences.setDisplayName(trimmed)
        }
    }

    fun setNativeLanguage(code: String) {
        _uiState.update { state ->
            state.copy(
                nativeLanguage = code,
                isReadyToProceed = state.isNameValid && code.isNotBlank(),
                showLanguageSelector = false
            )
        }
        viewModelScope.launch {
            userPreferences.setNativeLanguage(code)
        }
        checkModelStatus(code)
    }

    fun setShowLanguageSelector(show: Boolean) {
        _uiState.update { it.copy(showLanguageSelector = show) }
    }

    fun setShowOfflineLanguagesSheet(show: Boolean) {
        _uiState.update { it.copy(showOfflineLanguagesSheet = show) }
        if (show) {
            refreshDownloadedCount()
        }
    }

    fun checkModelStatus(lang: String) {
        viewModelScope.launch {
            val downloaded = modelManager.isDownloaded(lang)
            _uiState.update { it.copy(isModelDownloaded = downloaded) }
        }
    }

    fun downloadLanguageModel() {
        val lang = _uiState.value.nativeLanguage
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingModel = true, modelDownloadStatusMessage = null) }
            val result = modelManager.download(lang, requireWifi = false)
            val downloaded = modelManager.isDownloaded(lang)
            refreshDownloadedCount()
            _uiState.update {
                it.copy(
                    isDownloadingModel = false,
                    isModelDownloaded = downloaded,
                    modelDownloadStatusMessage = if (result.isSuccess) "¡Modelo descargado con éxito!" else result.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    private fun refreshDownloadedCount() {
        viewModelScope.launch {
            val downloaded = modelManager.downloadedLanguages()
            _uiState.update { it.copy(downloadedLanguagesCount = downloaded.size) }
        }
    }

    private fun validateName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isNotBlank() && trimmed.length <= 20
    }
}

class HomeViewModelFactory(
    private val userPreferences: UserPreferences
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(userPreferences) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

package com.worldwild.conexions.ui.screens

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.worldwild.conexions.data.preferences.UserPreferences
import com.worldwild.conexions.translation.ModelDownloadState
import com.worldwild.conexions.translation.ModelManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FakeModelManager : ModelManager {
    private val _downloadStates = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    override val downloadStates: StateFlow<Map<String, ModelDownloadState>> = _downloadStates.asStateFlow()

    override suspend fun isDownloaded(lang: String): Boolean = true
    override suspend fun download(lang: String, requireWifi: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun delete(lang: String): Result<Unit> = Result.success(Unit)
    override suspend fun downloadedLanguages(): Set<String> = setOf("en", "es")
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var userPreferences: UserPreferences
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { temporaryFolder.newFile("test_preferences.preferences_pb") }
        )
        userPreferences = UserPreferences(testDataStore)
        viewModel = HomeViewModel(userPreferences, FakeModelManager())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testDefaultLanguageAndEmptyName() = testScope.runTest {
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertNotNull(state.nativeLanguage)
        assertFalse(state.isNameValid)
        assertFalse(state.isReadyToProceed)
    }

    @Test
    fun testNameValidationAndButtonEnablement() = testScope.runTest {
        advanceUntilIdle()

        // Valid name
        viewModel.setDisplayName("Alice")
        advanceUntilIdle()
        var state = viewModel.uiState.value
        assertEquals("Alice", state.displayName)
        assertTrue(state.isNameValid)
        assertTrue(state.isReadyToProceed)

        // Too long name (> 20 chars)
        viewModel.setDisplayName("ThisNameIsWayTooLongAndExceedsTwentyCharacters")
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertEquals(20, state.displayName.length)

        // Blank name
        viewModel.setDisplayName("")
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertFalse(state.isNameValid)
        assertFalse(state.isReadyToProceed)
    }
}

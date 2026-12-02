package com.worldwild.conexions.ui.screens

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.worldwild.conexions.data.preferences.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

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
        viewModel = HomeViewModel(userPreferences)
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

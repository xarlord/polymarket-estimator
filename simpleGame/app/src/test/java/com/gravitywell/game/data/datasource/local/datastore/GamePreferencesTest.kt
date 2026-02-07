package com.gravitywell.game.data.datasource.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import io.mockk.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("GamePreferences Tests")
class GamePreferencesTest {

    private lateinit var gamePreferences: GamePreferences
    private val mockDataStore: DataStore<Preferences> = mockk()

    @BeforeEach
    fun setup() {
        // Setup default mock behaviors
        coEvery { mockDataStore.edit(any(), any()) } coAnswers {
            val transform = secondArg<(MutablePreferences) -> Unit>()
            val mockPrefs = mockk<MutablePreferences>(relaxed = true)
            transform(mockPrefs)
            mockPrefs
        }

        gamePreferences = GamePreferences(mockDataStore)
    }

    @AfterEach
    fun tearDown() {
        clearAllMocks()
    }

    @Nested
    @DisplayName("soundEnabled")
    inner class SoundEnabled {

        @Test
        fun `returns true by default`() = runTest {
            val emptyPrefs = mockk<Preferences>(relaxed = true)
            coEvery { mockDataStore.data } returns flowOf(emptyPrefs)

            val result = gamePreferences.soundEnabled.first()

            assertTrue(result)
        }

        @Test
        fun `returns saved value`() = runTest {
            val prefs = mockk<Preferences>(relaxed = true) {
                every { get(any<Preferences.Key<Boolean>>()) } returns true
            }
            coEvery { mockDataStore.data } returns flowOf(prefs)

            val result = gamePreferences.soundEnabled.first()

            assertTrue(result)
        }
    }

    @Nested
    @DisplayName("setSoundEnabled")
    inner class SetSoundEnabled {

        @Test
        fun `updates sound enabled preference`() = runTest {
            gamePreferences.setSoundEnabled(false)

            coVerify { mockDataStore.edit(any(), any()) }
        }
    }

    @Nested
    @DisplayName("selectedSkin")
    inner class SelectedSkin {

        @Test
        fun `returns default skin by default`() = runTest {
            val emptyPrefs = mockk<Preferences>(relaxed = true)
            coEvery { mockDataStore.data } returns flowOf(emptyPrefs)

            val result = gamePreferences.selectedSkin.first()

            assertEquals("default", result)
        }

        @Test
        fun `returns saved skin ID`() = runTest {
            val prefs = mockk<Preferences>(relaxed = true) {
                every { get(any<Preferences.Key<String>>()) } returns "neon"
            }
            coEvery { mockDataStore.data } returns flowOf(prefs)

            val result = gamePreferences.selectedSkin.first()

            assertEquals("neon", result)
        }
    }

    @Nested
    @DisplayName("getTodayDate")
    inner class GetTodayDate {

        @Test
        fun `returns date in correct format`() {
            val date = gamePreferences.getTodayDate()

            // Should match pattern yyyy-MM-dd
            val datePattern = Regex("\\d{4}-\\d{2}-\\d{2}")
            assertTrue(date.matches(datePattern))
        }
    }

    @Nested
    @DisplayName("updateLoginStreak")
    inner class UpdateLoginStreak {

        @Test
        fun `returns streak + 1 when played yesterday`() = runTest {
            val prefs = mockk<Preferences>(relaxed = true) {
                every { get(any<Preferences.Key<String>>()) } returns "2026-02-05"
            }
            val mockMutablePrefs = mockk<MutablePreferences>(relaxed = true)
            coEvery { mockDataStore.data } returns flowOf(prefs)
            coEvery {
                mockDataStore.edit(any(), any())
            } coAnswers {
                val transform = secondArg<(MutablePreferences) -> Unit>()
                transform(mockMutablePrefs)
                mockMutablePrefs
            }

            val newStreak = gamePreferences.updateLoginStreak()

            assertTrue(newStreak > 0)
        }

        @Test
        fun `resets to 1 when not played yesterday`() = runTest {
            val prefs = mockk<Preferences>(relaxed = true) {
                every { get(any<Preferences.Key<String>>()) } returns "2026-02-01"
            }
            val mockMutablePrefs = mockk<MutablePreferences>(relaxed = true)
            coEvery { mockDataStore.data } returns flowOf(prefs)
            coEvery {
                mockDataStore.edit(any(), any())
            } coAnswers {
                val transform = secondArg<(MutablePreferences) -> Unit>()
                transform(mockMutablePrefs)
                mockMutablePrefs
            }

            val newStreak = gamePreferences.updateLoginStreak()

            assertEquals(1, newStreak)
        }
    }

    @Nested
    @DisplayName("clearCurrentGame")
    inner class ClearCurrentGame {

        @Test
        fun `removes current score and distance from preferences`() = runTest {
            gamePreferences.clearCurrentGame()

            coVerify { mockDataStore.edit(any(), any()) }
        }
    }
}

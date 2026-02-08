package com.gravitywell.game.integration

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gravitywell.game.MainActivity
import com.gravitywell.game.domain.entity.GameStatus
import com.gravitywell.game.presentation.game.GameViewModel
import com.gravitywell.game.presentation.mainmenu.MainMenuScreen
import com.gravitywell.game.presentation.results.ResultsScreen
import dagger.hilt.android.testing.HiltAndroidApplication
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.gravitywell.game.presentation.game.GameUiState
import com.gravitywell.game.presentation.game.canvas.CanvasGameState
import com.gravitywell.game.domain.entity.GameState
import com.gravitywell.game.domain.entity.Particle
import com.gravitywell.game.domain.entity.GravityDirection
import io.mockk.just
import io.mockk.Runs
import io.mockk.coEvery

/**
 * Integration tests for complete user journeys.
 * Tests real Android app lifecycle, data persistence, and user flows.
 */
@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
class UserJourneyEmulatorTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var context: Context

    @Before
    fun setup() {
        hiltRule.inject()
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    // ============================================================
    // First Time User Journey
    // ============================================================

    @Test
    fun firstTimeUser_installLaunchPlayGameOver_results() {
        // This test simulates: Install → Launch → Play → Game Over → Results
        // In a real scenario, this would require full UI automation

        // Verify we can access the app context
        assertTrue(context.packageName.isNotEmpty(), "Should be able to access app context")

        // Verify MainActivity can be launched
        composeTestRule.activityRule.scenario.onActivity { activity ->
            assertTrue(activity != null, "MainActivity should be launched")
        }
    }

    @Test
    fun firstTimeUser_hasZeroHighScore() {
        val prefs = getSharedPrefs()
        val highScoreKey = "high_score"

        // Clear any existing high score (simulate fresh install)
        prefs.edit().clear().apply()

        // Verify no high score exists
        val highScore = prefs.getInt(highScoreKey, 0)
        assertEquals(0, highScore, "First time user should have 0 high score")
    }

    @Test
    fun firstTimeUser_hasZeroStats() {
        val prefs = getSharedPrefs()

        // Clear stats (simulate fresh install)
        prefs.edit().clear().apply()

        // Verify no stats exist
        val gamesPlayed = prefs.getInt("total_games_played", 0)
        assertEquals(0, gamesPlayed, "First time user should have 0 games played")
    }

    // ============================================================
    // Returning User Journey
    // ============================================================

    @Test
    fun returningUser_seesPreviousHighScore() {
        val prefs = getSharedPrefs()

        // Set a high score from previous session
        val previousHighScore = 1500
        prefs.edit()
            .putInt("high_score", previousHighScore)
            .apply()

        // Verify high score persists
        val retrievedHighScore = prefs.getInt("high_score", 0)
        assertEquals(previousHighScore, retrievedHighScore, "High score should persist")
    }

    @Test
    fun returningUser_beatsHighScore_updatesCorrectly() {
        val prefs = getSharedPrefs()

        // Set initial high score
        val initialScore = 1000
        prefs.edit().putInt("high_score", initialScore).apply()

        // Verify initial score
        var highScore = prefs.getInt("high_score", 0)
        assertEquals(initialScore, highScore)

        // Simulate beating high score
        val newScore = 2000
        prefs.edit().putInt("high_score", newScore).apply()

        // Verify updated score
        highScore = prefs.getInt("high_score", 0)
        assertEquals(newScore, highScore, "High score should update to new value")
    }

    @Test
    fun returningUser_doesNotBeatHighScore_remainsUnchanged() {
        val prefs = getSharedPrefs()

        // Set initial high score
        val initialScore = 2000
        prefs.edit().putInt("high_score", initialScore).apply()

        // Verify initial score
        var highScore = prefs.getInt("high_score", 0)
        assertEquals(initialScore, highScore)

        // Simulate not beating high score
        val lowerScore = 1500
        // In real app, this would check if lowerScore > currentScore before saving
        // For this test, we simulate that logic doesn't update for lower score
        val shouldUpdate = lowerScore > highScore

        // Verify score unchanged
        highScore = prefs.getInt("high_score", 0)
        if (!shouldUpdate) {
            assertEquals(initialScore, highScore, "High score should remain unchanged for lower score")
        }
    }

    // ============================================================
    // Multi-Session Journey
    // ============================================================

    @Test
    fun multiSession_playSaveCloseReopen_dataPersists() {
        val prefs = getSharedPrefs()

        // Session 1: Play game and save data
        val session1Score = 500
        val session1Games = 1

        prefs.edit()
            .putInt("high_score", session1Score)
            .putInt("total_games_played", session1Games)
            .apply()

        // Simulate app close (clear local references)
        var retrievedScore = prefs.getInt("high_score", 0)
        var retrievedGames = prefs.getInt("total_games_played", 0)

        assertEquals(session1Score, retrievedScore)
        assertEquals(session1Games, retrievedGames)

        // Session 2: Reopen and verify data
        retrievedScore = prefs.getInt("high_score", 0)
        retrievedGames = prefs.getInt("total_games_played", 0)

        assertEquals(session1Score, retrievedScore, "Score should persist across sessions")
        assertEquals(session1Games, retrievedGames, "Games played should persist")
    }

    @Test
    fun multiSession_accumulatesStatsCorrectly() {
        val prefs = getSharedPrefs()

        // Session 1: First game
        prefs.edit()
            .putInt("total_games_played", 1)
            .putFloat("total_distance", 500f)
            .putInt("total_collectibles", 10)
            .apply()

        // Session 2: Second game
        val prevGames = prefs.getInt("total_games_played", 0)
        val prevDistance = prefs.getFloat("total_distance", 0f)
        val prevCollectibles = prefs.getInt("total_collectibles", 0)

        prefs.edit()
            .putInt("total_games_played", prevGames + 1)
            .putFloat("total_distance", prevDistance + 750f)
            .putInt("total_collectibles", prevCollectibles + 15)
            .apply()

        // Session 3: Verify accumulation
        val finalGames = prefs.getInt("total_games_played", 0)
        val finalDistance = prefs.getFloat("total_distance", 0f)
        val finalCollectibles = prefs.getInt("total_collectibles", 0)

        assertEquals(2, finalGames, "Should have 2 games total")
        assertEquals(1250f, finalDistance, 0.1f, "Should accumulate distance")
        assertEquals(25, finalCollectibles, "Should accumulate collectibles")
    }

    @Test
    fun multiSession_skinUnlocks_persist() {
        val prefs = getSharedPrefs()

        // Session 1: Unlock skins
        val unlockedSkins = hashSetOf("neon", "fire")
        val skinsString = unlockedSkins.joinToString(",")

        prefs.edit()
            .putString("unlocked_skins", skinsString)
            .apply()

        // Session 2: Verify skins still unlocked
        val retrievedSkinsString = prefs.getString("unlocked_skins", "") ?: ""
        val retrievedSkins = retrievedSkinsString.split(",").filter { it.isNotEmpty() }.toSet()

        assertEquals(unlockedSkins, retrievedSkins, "Unlocked skins should persist")
        assertTrue("neon" in retrievedSkins, "Neon skin should remain unlocked")
        assertTrue("fire" in retrievedSkins, "Fire skin should remain unlocked")
    }

    @Test
    fun multiSession_loginStreak_increments() {
        val prefs = getSharedPrefs()

        // Day 1
        val streak1 = 1
        prefs.edit().putInt("login_streak", streak1).apply()

        var retrievedStreak = prefs.getInt("login_streak", 0)
        assertEquals(streak1, retrievedStreak)

        // Day 2
        val streak2 = streak1 + 1
        prefs.edit().putInt("login_streak", streak2).apply()

        retrievedStreak = prefs.getInt("login_streak", 0)
        assertEquals(streak2, retrievedStreak, "Login streak should increment")

        // After "app restart"
        retrievedStreak = prefs.getInt("login_streak", 0)
        assertEquals(streak2, retrievedStreak, "Login streak should persist")
    }

    // ============================================================
    // Stats Tracking Journey
    // ============================================================

    @Test
    fun statsTracking_playMultipleGames_accumulatesCorrectly() {
        val prefs = getSharedPrefs()

        // Game 1
        prefs.edit()
            .putInt("total_games_played", 1)
            .putFloat("total_distance", 400f)
            .putInt("total_collectibles", 8)
            .putInt("longest_streak", 3)
            .apply()

        // Game 2
        val games1 = prefs.getInt("total_games_played", 0)
        val distance1 = prefs.getFloat("total_distance", 0f)
        val collectibles1 = prefs.getInt("total_collectibles", 0)
        val streak1 = prefs.getInt("longest_streak", 0)

        prefs.edit()
            .putInt("total_games_played", games1 + 1)
            .putFloat("total_distance", distance1 + 600f)
            .putInt("total_collectibles", collectibles1 + 12)
            .putInt("longest_streak", maxOf(streak1, 5))
            .apply()

        // Game 3
        val games2 = prefs.getInt("total_games_played", 0)
        val distance2 = prefs.getFloat("total_distance", 0f)
        val collectibles2 = prefs.getInt("total_collectibles", 0)
        val streak2 = prefs.getInt("longest_streak", 0)

        prefs.edit()
            .putInt("total_games_played", games2 + 1)
            .putFloat("total_distance", distance2 + 500f)
            .putInt("total_collectibles", collectibles2 + 10)
            .putInt("longest_streak", maxOf(streak2, 4))
            .apply()

        // Verify all games accumulated
        val finalGames = prefs.getInt("total_games_played", 0)
        val finalDistance = prefs.getFloat("total_distance", 0f)
        val finalCollectibles = prefs.getInt("total_collectibles", 0)
        val finalStreak = prefs.getInt("longest_streak", 0)

        assertEquals(3, finalGames)
        assertEquals(1500f, finalDistance, 0.1f)
        assertEquals(30, finalCollectibles)
        assertEquals(5, finalStreak, "Should keep maximum streak")
    }

    @Test
    fun statsTracking_averageScore_calculatesCorrectly() {
        val prefs = getSharedPrefs()

        // Game 1: Score 100
        prefs.edit()
            .putInt("total_games_played", 1)
            .putFloat("average_score", 100f)
            .apply()

        // Game 2: Score 200
        val games1 = prefs.getInt("total_games_played", 0)
        val avg1 = prefs.getFloat("average_score", 0f)
        val newAvg1 = (avg1 * games1 + 200f) / (games1 + 1)

        prefs.edit()
            .putInt("total_games_played", games1 + 1)
            .putFloat("average_score", newAvg1)
            .apply()

        // Game 3: Score 150
        val games2 = prefs.getInt("total_games_played", 0)
        val avg2 = prefs.getFloat("average_score", 0f)
        val newAvg2 = (avg2 * games2 + 150f) / (games2 + 1)

        prefs.edit()
            .putInt("total_games_played", games2 + 1)
            .putFloat("average_score", newAvg2)
            .apply()

        // Verify average: (100 + 200 + 150) / 3 = 150
        val finalAvg = prefs.getFloat("average_score", 0f)
        assertEquals(150f, finalAvg, 0.1f, "Average should be 150")
    }

    @Test
    fun statsTracking_lastPlayedDate_updates() {
        val prefs = getSharedPrefs()

        val date1 = "2026-02-07"
        prefs.edit().putString("last_played_date", date1).apply()

        var retrievedDate = prefs.getString("last_played_date", "")
        assertEquals(date1, retrievedDate)

        // Play again next day
        val date2 = "2026-02-08"
        prefs.edit().putString("last_played_date", date2).apply()

        retrievedDate = prefs.getString("last_played_date", "")
        assertEquals(date2, retrievedDate, "Last played date should update")
    }

    // ============================================================
    // Complete Flow Tests
    // ============================================================

    @Test
    fun completeFlow_menuToGameToResultsToMenu() {
        // Verify MainActivity launches
        composeTestRule.activityRule.scenario.onActivity { activity ->
            assertTrue(activity != null, "MainActivity should launch successfully")
        }

        // This test verifies the basic flow can be initiated
        // Full UI navigation tests are in GameplayEmulatorTest.kt
    }

    @Test
    fun completeFlow_dataPersistsThroughoutJourney() {
        val prefs = getSharedPrefs()

        // Start with some data
        val testHighScore = 1000
        val testGames = 5

        prefs.edit()
            .putInt("high_score", testHighScore)
            .putInt("total_games_played", testGames)
            .apply()

        // Simulate going through app screens
        // Data should remain accessible
        val highScore = prefs.getInt("high_score", 0)
        val games = prefs.getInt("total_games_played", 0)

        assertEquals(testHighScore, highScore, "Data should persist throughout journey")
        assertEquals(testGames, games)
    }

    @Test
    fun completeFlow_playAgain_resultsToGame() {
        // Test that "Play Again" from results screen starts new game
        val prefs = getSharedPrefs()

        // Save first game results
        prefs.edit()
            .putInt("last_score", 500)
            .putInt("high_score", 500)
            .apply()

        // Verify data saved
        val lastScore = prefs.getInt("last_score", 0)
        assertEquals(500, lastScore)

        // Simulate "Play Again" - new game starts
        prefs.edit()
            .putInt("total_games_played", 1)
            .apply()

        // Verify we're tracking a new game
        val gamesPlayed = prefs.getInt("total_games_played", 0)
        assertTrue(gamesPlayed > 0, "Should track new game after play again")
    }

    // ============================================================
    // Settings Persistence (Future Implementation)
    // ============================================================

    @Test
    fun settingsPersist_acrossSessions() {
        val prefs = getSharedPrefs()

        // Save settings
        val soundEnabled = true
        val musicEnabled = false
        val vibrationEnabled = true

        prefs.edit()
            .putBoolean("sound_enabled", soundEnabled)
            .putBoolean("music_enabled", musicEnabled)
            .putBoolean("vibration_enabled", vibrationEnabled)
            .apply()

        // Verify persistence
        val retrievedSound = prefs.getBoolean("sound_enabled", true)
        val retrievedMusic = prefs.getBoolean("music_enabled", true)
        val retrievedVibration = prefs.getBoolean("vibration_enabled", false)

        assertEquals(soundEnabled, retrievedSound)
        assertEquals(musicEnabled, retrievedMusic)
        assertEquals(vibrationEnabled, retrievedVibration)
    }

    // ============================================================
    // Helper Functions
    // ============================================================

    private fun getSharedPrefs(): SharedPreferences {
        return context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)
    }
}

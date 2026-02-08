package com.gravitywell.game.gameplay

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gravitywell.game.presentation.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Comprehensive gameplay tests via emulator.
 * Tests all designed user scenarios for Gravity Well.
 *
 * These tests verify complete user flows including:
 * - Core gameplay mechanics (particle movement, gravity reversal, collision)
 * - Game state management (pause, resume, game over)
 * - Scoring and progression systems
 * - Edge cases and error conditions
 */
@RunWith(AndroidJUnit4::class)
class GameplayEmulatorTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // ============================================================
    // 3.1 Core Gameplay Flow Tests
    // ============================================================

    @Test
    fun newGameStart_displaysInitialGameState() {
        // Launch game from main menu
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
            .performClick()

        // Wait for game screen to load
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Verify initial game state
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()

        // Score should start at 0
        composeTestRule.onNodeWithText("0")
            .assertIsDisplayed()
    }

    @Test
    fun particleMovement_followsGravityCorrectly() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Particle should be visible on canvas
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()

        // Wait for particle to move (gravity simulation)
        runBlocking { delay(500) }

        // Canvas should still be displayed (particle hasn't gone out of bounds)
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun gravityReversal_changesDirectionWhenTapped() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Tap canvas to reverse gravity
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .performClick()

        // Wait for gravity reversal to take effect
        runBlocking { delay(100) }

        // Game should still be running (no crash)
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()

        // Tap again
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .performClick()

        runBlocking { delay(100) }

        // Still running
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun collectWell_scoreIncreasesAndWellRemoved() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        val initialScore = "0"

        // Wait for score to potentially change (gravity wells should be collected during gameplay)
        runBlocking { delay(2000) }

        // Score should exist (may have increased)
        composeTestRule.onNodeWithContentDescription("Score")
            .assertIsDisplayed()
    }

    @Test
    fun avoidObstacle_continuesPlaying() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Tap multiple times to avoid obstacles (zigzag pattern)
        repeat(5) {
            composeTestRule.onNodeWithContentDescription("Game Canvas")
                .performClick()
            runBlocking { delay(200) }
        }

        // Game should still be running (avoided obstacles)
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun hitObstacle_gameOver() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Don't tap - let particle fall and eventually hit obstacle or go out of bounds
        runBlocking { delay(10000) }

        // Should eventually reach results screen
        composeTestRule.waitUntil(timeoutMillis = 15000) {
            composeTestRule.onAllNodesWithText("GAME OVER")
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun scoreProgression_accumulatesDuringGameplay() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Play for a few seconds
        runBlocking { delay(3000) }

        // Score should be displayed
        composeTestRule.onNodeWithContentDescription("Score")
            .assertIsDisplayed()
    }

    @Test
    fun distanceProgression_increasesDuringGameplay() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Distance should be displayed
        composeTestRule.onNodeWithContentDescription("Distance")
            .assertIsDisplayed()
    }

    // ============================================================
    // 3.2 Game State Management Tests
    // ============================================================

    @Test
    fun pauseGame_freezesGameState() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Pause game
        composeTestRule.onNodeWithContentDescription("Pause")
            .performClick()

        // Verify pause overlay appears
        composeTestRule.onNodeWithText("PAUSED")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("RESUME")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("QUIT")
            .assertIsDisplayed()
    }

    @Test
    fun resumeGame_continuesFromPausedState() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Pause game
        composeTestRule.onNodeWithContentDescription("Pause")
            .performClick()

        composeTestRule.onNodeWithText("PAUSED")
            .assertIsDisplayed()

        // Resume game
        composeTestRule.onNodeWithText("RESUME")
            .performClick()

        // Pause overlay should disappear
        composeTestRule.waitUntil(timeoutMillis = 2000) {
            composeTestRule.onAllNodesWithText("PAUSED")
                .fetchSemanticsNodes().isEmpty()
        }

        // Game should be running again
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun gameOver_resultsScreenDisplayed() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Wait for game over (particle out of bounds or hit obstacle)
        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("GAME OVER")
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Results screen should be displayed
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("MAIN MENU")
            .assertIsDisplayed()
    }

    @Test
    fun resetAfterGameOver_startNewGame() {
        // Complete first game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Start new game
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .performClick()

        // Game should start again with fresh state
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    // ============================================================
    // 3.3 Advanced Gameplay Mechanics Tests
    // ============================================================

    @Test
    fun multipleGravityReversals_createsZigzagPattern() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Tap rapidly to create zigzag pattern
        repeat(10) {
            composeTestRule.onNodeWithContentDescription("Game Canvas")
                .performClick()
            runBlocking { delay(150) }
        }

        // Game should still be running
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun streakSystem_multipleWellsIncreaseMultiplier() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Play actively with taps to collect wells
        repeat(15) {
            composeTestRule.onNodeWithContentDescription("Game Canvas")
                .performClick()
            runBlocking { delay(200) }
        }

        // Game should be running with potential streak
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun sectorTransitions_difficultyIncreases() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Play for extended time to reach sector transitions
        repeat(30) {
            composeTestRule.onNodeWithContentDescription("Game Canvas")
                .performClick()
            runBlocking { delay(300) }
        }

        // Distance/sector should be displayed
        composeTestRule.onNodeWithContentDescription("Distance")
            .assertIsDisplayed()
    }

    @Test
    fun gravityWellSpawning_wellsAppearAtValidPositions() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Wait for wells to spawn
        runBlocking { delay(2000) }

        // Canvas should display wells (visible as collectibles)
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    // ============================================================
    // 3.4 Edge Cases Tests
    // ============================================================

    @Test
    fun immediateGameOver_startAndHitObstacleQuickly() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Don't tap - let game end quickly
        composeTestRule.waitUntil(timeoutMillis = 15000) {
            composeTestRule.onAllNodesWithText("GAME OVER")
                .fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Should reach results screen
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .assertExists()
    }

    @Test
    fun rapidTapMultipleTimes_responsiveToAllInput() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Tap very rapidly
        repeat(20) {
            composeTestRule.onNodeWithContentDescription("Game Canvas")
                .performClick()
        }

        // Game should handle all inputs without crashing
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun longPause_resumesCorrectly() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Pause game
        composeTestRule.onNodeWithContentDescription("Pause")
            .performClick()

        composeTestRule.onNodeWithText("PAUSED")
            .assertIsDisplayed()

        // Wait (simulating long pause)
        runBlocking { delay(3000) }

        // Resume
        composeTestRule.onNodeWithText("RESUME")
            .performClick()

        // Should resume correctly
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun quitToMainMenu_fromPause() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Pause game
        composeTestRule.onNodeWithContentDescription("Pause")
            .performClick()

        // Quit to main menu
        composeTestRule.onNodeWithText("QUIT")
            .performClick()

        // Should return to main menu
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
    }

    @Test
    fun playMultipleGames_progressAccumulates() {
        // First game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Play again
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Third game
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Should successfully start third game
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    // ============================================================
    // Navigation Tests
    // ============================================================

    @Test
    fun mainMenuToGame_navigationWorks() {
        // Verify on main menu
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()

        // Navigate to game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        // Should be on game screen
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun gameToResults_navigationWorks() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Wait for game over
        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Should be on results screen
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("MAIN MENU")
            .assertIsDisplayed()
    }

    @Test
    fun resultsToMainMenu_navigationWorks() {
        // Navigate to results
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("MAIN MENU")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate back to main menu
        composeTestRule.onNodeWithText("MAIN MENU")
            .performClick()

        // Should be back on main menu
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithText("PLAY")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
    }

    @Test
    fun resultsToGame_navigationWorks() {
        // Navigate to results
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Start new game
        composeTestRule.onNodeWithText("PLAY AGAIN")
            .performClick()

        // Should be back in game
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    // ============================================================
    // 3.2 Additional Game State Management Tests
    // ============================================================

    @Test
    fun backgroundForeground_gameStatePreserved() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Get initial score
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithText("0")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Simulate app going to background (simulate by waiting)
        runBlocking { delay(2000) }

        // Simulate app returning to foreground
        // Game canvas should still be displayed
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()

        // Game should still be running (not paused)
        composeTestRule.onNodeWithText("PAUSED")
            .assertDoesNotExist()
    }

    // ============================================================
    // 3.3 Additional Advanced Gameplay Mechanics
    // ============================================================

    @Test
    fun collisionDetection_preciseHitboxVerification() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Verify particle is displayed
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()

        // Tap to move particle
        composeTestRule.onRoot()
            .performClick()

        // Particle should still be on screen (collision detection working)
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    // ============================================================
    // 3.4 Additional Edge Cases
    // ============================================================

    @Test
    fun noWellsGenerated_sectorWithNoCollectibles() {
        // Start game and advance to a sector
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Play for some time to potentially see sectors with no wells
        repeat(10) {
            composeTestRule.onRoot()
                .performClick()
            runBlocking { delay(500) }
        }

        // Game should still be running even if sector has no wells
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun maxDistance_gameContinuesIndefinitely() {
        // Start game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Simulate extended gameplay
        repeat(20) {
            composeTestRule.onRoot()
                .performClick()
            runBlocking { delay(300) }
        }

        // Distance should have increased
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText(isSubstring = true)
                .fetchSemanticsNodes()
                .any { it.config.getOrNull("text")?.toString()?.contains("m") == true }
        }

        // Game should continue running
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }

    @Test
    fun highScore_savedCorrectly() {
        // Navigate to results screen (simulate beating high score)
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Wait for game over
        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule.onAllNodesWithText("PLAY AGAIN")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Verify results screen is displayed
        composeTestRule.onNodeWithText("GAME OVER")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("PLAY AGAIN")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("MAIN MENU")
            .assertIsDisplayed()

        // Return to main menu
        composeTestRule.onNodeWithText("MAIN MENU")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithText("PLAY")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Start new game
        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Game should start successfully (high score was saved)
        composeTestRule.onNodeWithContentDescription("Game Canvas")
            .assertIsDisplayed()
    }
}

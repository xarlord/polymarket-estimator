package com.gravitywell.game.presentation.results

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests for ResultsScreen.
 * Tests score display, button interactions, and navigation.
 */
@RunWith(AndroidJUnit4::class)
class ResultsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun gameOverText_isDisplayed() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("GAME OVER")
            .assertIsDisplayed()
    }

    @Test
    fun playAgainButton_triggersCallback_whenClicked() {
        var playAgainClicked = false
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = { playAgainClicked = true },
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("PLAY AGAIN")
            .performClick()

        assert(playAgainClicked) { "Expected onPlayAgain to be called" }
    }

    @Test
    fun mainMenuButton_triggersCallback_whenClicked() {
        var mainMenuClicked = false
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = { mainMenuClicked = true }
            )
        }

        composeTestRule.onNodeWithText("MAIN MENU")
            .performClick()

        assert(mainMenuClicked) { "Expected onMainMenu to be called" }
    }

    @Test
    fun allButtons_areClickable() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("PLAY AGAIN")
            .assertHasClickAction()

        composeTestRule.onNodeWithText("MAIN MENU")
            .assertHasClickAction()
    }

    @Test
    fun playAgainButton_isLarger_thanMainMenuButton() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        val playAgainBounds = composeTestRule
            .onNodeWithText("PLAY AGAIN")
            .fetchSemanticsNode()
            .boundsInRoot

        val mainMenuBounds = composeTestRule
            .onNodeWithText("MAIN MENU")
            .fetchSemanticsNode()
            .boundsInRoot

        assert(playAgainBounds.height > mainMenuBounds.height) {
            "Expected PLAY AGAIN button to be larger (80% of button area)"
        }
    }
}

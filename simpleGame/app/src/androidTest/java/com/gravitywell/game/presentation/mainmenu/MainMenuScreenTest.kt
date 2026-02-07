package com.gravitywell.game.presentation.mainmenu

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests for MainMenuScreen.
 * Tests play button interaction and accessibility.
 */
@RunWith(AndroidJUnit4::class)
class MainMenuScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun playButton_isDisplayed() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
    }

    @Test
    fun playButton_triggersOnStartGame_whenClicked() {
        var started = false
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = { started = true })
        }

        composeTestRule.onNodeWithText("PLAY")
            .performClick()

        assert(started) { "Expected onStartGame to be called" }
    }

    @Test
    fun titleText_isDisplayed() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.onNodeWithText("GRAVITY")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("WELL")
            .assertIsDisplayed()
    }

    @Test
    fun playButton_isClickable() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.onNodeWithText("PLAY")
            .assertHasClickAction()
    }

    @Test
    fun playButton_hasMinTouchSize() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.onNodeWithText("PLAY")
            .assert(isDisplayed())
            .assert(hasMinTouchTargetSize())
    }
}

/**
 * Helper to check minimum touch target size (48dp).
 */
private fun hasMinTouchTargetSize() = SemanticsMatcher("hasMinTouchTargetSize") { node ->
    val size = node.boundsInRoot
    size.width >= 48 && size.height >= 48
}

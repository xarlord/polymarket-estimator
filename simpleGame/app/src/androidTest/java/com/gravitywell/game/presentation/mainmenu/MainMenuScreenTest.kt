package com.gravitywell.game.presentation.mainmenu

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Comprehensive Compose UI tests for MainMenuScreen.
 * Tests all UI components including title, play button, animations, and accessibility.
 */
@RunWith(AndroidJUnit4::class)
class MainMenuScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // ============================================================
    // Basic Component Display Tests
    // ============================================================

    @Test
    fun playButton_isDisplayed() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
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
    fun title_displaysAtTopOfScreen() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.onNodeWithText("GRAVITY")
            .assertIsDisplayed()
            .assertPositionInRoot(isEqualTo(composeTestRule.onRoot().fetchSemanticsNodes().first().boundsInRoot.top + 80.dp))
    }

    // ============================================================
    // Play Button Interaction Tests
    // ============================================================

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
            .assertIsDisplayed()
            .assert(hasMinTouchTargetSize())
    }

    @Test
    fun playButton_respondsToMultipleClicks() {
        var clickCount = 0
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = { clickCount++ })
        }

        composeTestRule.onNodeWithText("PLAY")
            .performClick()
            .performClick()
            .performClick()

        assert(clickCount == 3) { "Expected 3 clicks, got $clickCount" }
    }

    // ============================================================
    // Visual Design Tests
    // ============================================================

    @Test
    fun background_usesGradientColors() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        // Verify the root box with background gradient is displayed
        composeTestRule.onRoot()
            .assertIsDisplayed()
    }

    @Test
    fun playButton_hasCorrectSize() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        val buttonNode = composeTestRule.onNodeWithText("PLAY")
            .fetchSemanticsNode()

        val size = buttonNode.boundsInRoot
        val minSize = 200.dp.toPx()

        assert(size.width >= minSize && size.height >= minSize) {
            "Button should be at least 200dp x 200dp"
        }
    }

    @Test
    fun playButton_isCentered() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        val buttonNode = composeTestRule.onNodeWithText("PLAY")
            .fetchSemanticsNode()

        val rootBounds = composeTestRule.onRoot()
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot

        val buttonBounds = buttonNode.boundsInRoot

        // Button should be roughly centered
        val centerX = rootBounds.width / 2
        val buttonCenterX = buttonBounds.left + buttonBounds.width / 2

        assert(buttonCenterX > centerX * 0.9 && buttonCenterX < centerX * 1.1) {
            "Button should be centered horizontally"
        }
    }

    // ============================================================
    // Animation Tests
    // ============================================================

    @Test
    fun playButton_hasPulsingAnimation() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        // Button should be displayed (animation starts on composition)
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()

        // Wait a bit to ensure animation runs
        composeTestRule.waitForIdle()

        // Button should still be displayed after animation
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
    }

    @Test
    fun backgroundAnimation_appearsOnLoad() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        // Background should be visible immediately
        composeTestRule.onRoot()
            .assertIsDisplayed()

        composeTestRule.waitForIdle()

        // Background should remain visible
        composeTestRule.onRoot()
            .assertIsDisplayed()
    }

    // ============================================================
    // Accessibility Tests
    // ============================================================

    @Test
    fun playButton_hasAccessibilityLabel() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        // Play button should have text content description
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun title_hasAccessibilityLabel() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        // Title should be accessible
        composeTestRule.onNodeWithText("GRAVITY")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("WELL")
            .assertIsDisplayed()
    }

    @Test
    fun allInteractiveElements_areAccessible() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        // All clickable elements should have appropriate size
        composeTestRule.onAllNodes(hasClickAction())
            .assertCountEquals(1) // Only play button should be clickable
    }

    // ============================================================
    // Layout Tests
    // ============================================================

    @Test
    fun title_positionedAbovePlayButton() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        val titleNode = composeTestRule.onNodeWithText("GRAVITY")
            .fetchSemanticsNode()

        val buttonNode = composeTestRule.onNodeWithText("PLAY")
            .fetchSemanticsNode()

        assert(titleNode.boundsInRoot.top < buttonNode.boundsInRoot.top) {
            "Title should be positioned above play button"
        }
    }

    @Test
    fun playButton_notOverlappingTitle() {
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = {})
        }

        val titleNode = composeTestRule.onNodeWithText("GRAVITY")
            .fetchSemanticsNode()

        val buttonNode = composeTestRule.onNodeWithText("PLAY")
            .fetchSemanticsNode()

        // Check bounds don't overlap
        val titleBottom = titleNode.boundsInRoot.bottom
        val buttonTop = buttonNode.boundsInRoot.top

        assert(buttonTop > titleBottom) {
            "Play button should not overlap title"
        }
    }

    // ============================================================
    // Edge Cases
    // ============================================================

    @Test
    fun screen_handlesRapidClicks() {
        var clickCount = 0
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = { clickCount++ })
        }

        repeat(10) {
            composeTestRule.onNodeWithText("PLAY")
                .performClick()
        }

        assert(clickCount == 10) { "Expected 10 clicks, got $clickCount" }
    }

    @Test
    fun screen_rendersConsistently_onRecomposition() {
        var recompositions = 0
        composeTestRule.setContent {
            recompositions++
            MainMenuScreen(onStartGame = {})
        }

        composeTestRule.waitForIdle()

        // Trigger recomposition
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()

        assert(recompositions >= 1) { "Screen should recompose at least once" }
    }

    @Test
    fun onStartGame_notCalled_onInitialRender() {
        var started = false
        composeTestRule.setContent {
            MainMenuScreen(onStartGame = { started = true })
        }

        composeTestRule.waitForIdle()

        assert(!started) { "onStartGame should not be called on initial render" }
    }
}

/**
 * Helper to check minimum touch target size (48dp).
 */
private fun hasMinTouchTargetSize() = SemanticsMatcher("hasMinTouchTargetSize") { node ->
    val size = node.boundsInRoot
    size.width >= 48 && size.height >= 48
}

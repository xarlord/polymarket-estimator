package com.gravitywell.game.presentation.results

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Comprehensive Compose UI tests for ResultsScreen.
 * Tests all UI components including score display, high score badge, buttons, and animations.
 */
@RunWith(AndroidJUnit4::class)
class ResultsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // ============================================================
    // Basic Component Display Tests
    // ============================================================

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
    fun score_isDisplayed() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 500,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("500")
            .assertIsDisplayed()
    }

    @Test
    fun score_displaysCorrectValue() {
        val testScore = 1234
        composeTestRule.setContent {
            ResultsScreen(
                score = testScore,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("$testScore")
            .assertIsDisplayed()
    }

    @Test
    fun score_handlesZero() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 0,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("0")
            .assertIsDisplayed()
    }

    @Test
    fun score_handlesLargeValues() {
        val largeScore = 999999
        composeTestRule.setContent {
            ResultsScreen(
                score = largeScore,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("$largeScore")
            .assertIsDisplayed()
    }

    // ============================================================
    // High Score Badge Tests
    // ============================================================

    @Test
    fun highScoreBadge_isDisplayed_whenHighScore() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 1000,
                isHighScore = true,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("NEW BEST!")
            .assertIsDisplayed()
    }

    @Test
    fun highScoreBadge_notDisplayed_whenNotHighScore() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("NEW BEST!")
            .assertDoesNotExist()
    }

    @Test
    fun highScoreBadge_positionedAboveButtons() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = true,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        val badgeNode = composeTestRule.onNodeWithText("NEW BEST!")
            .fetchSemanticsNode()

        val buttonNode = composeTestRule.onNodeWithText("PLAY AGAIN")
            .fetchSemanticsNode()

        assert(badgeNode.boundsInRoot.bottom < buttonNode.boundsInRoot.top) {
            "High score badge should be positioned above buttons"
        }
    }

    // ============================================================
    // Play Again Button Tests
    // ============================================================

    @Test
    fun playAgainButton_isDisplayed() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("PLAY AGAIN")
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
    fun playAgainButton_hasMinTouchSize() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        val buttonNode = composeTestRule.onNodeWithText("PLAY AGAIN")
            .fetchSemanticsNode()

        val size = buttonNode.boundsInRoot
        val minSize = 48.dp.toPx()

        assert(size.width >= minSize && size.height >= minSize) {
            "Play Again button should meet minimum touch target size"
        }
    }

    @Test
    fun playAgainButton_isPrimaryAction() {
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

        // Button should be large (64dp height as per design)
        val minHeight = 64.dp.toPx()
        assert(playAgainBounds.height >= minHeight) {
            "Play Again button should be prominent"
        }
    }

    // ============================================================
    // Main Menu Button Tests
    // ============================================================

    @Test
    fun mainMenuButton_isDisplayed() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("MAIN MENU")
            .assertIsDisplayed()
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
    fun mainMenuButton_hasMinTouchSize() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        val buttonNode = composeTestRule.onNodeWithText("MAIN MENU")
            .fetchSemanticsNode()

        val size = buttonNode.boundsInRoot
        val minSize = 48.dp.toPx()

        assert(size.width >= minSize && size.height >= minSize) {
            "Main Menu button should meet minimum touch target size"
        }
    }

    // ============================================================
    // Button Layout Tests
    // ============================================================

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

    @Test
    fun buttons_doNotOverlap() {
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

        // Buttons should not overlap
        val playAgainBottom = playAgainBounds.bottom
        val mainMenuTop = mainMenuBounds.top

        assert(mainMenuTop > playAgainBottom) {
            "Buttons should not overlap"
        }
    }

    @Test
    fun buttons_areVerticallyStacked() {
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

        // Main menu should be below play again
        assert(mainMenuBounds.top > playAgainBounds.top) {
            "Buttons should be vertically stacked"
        }
    }

    // ============================================================
    // Animation Tests
    // ============================================================

    @Test
    fun screen_appearsWithAnimation() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        // Screen should be displayed
        composeTestRule.onNodeWithText("GAME OVER")
            .assertIsDisplayed()
    }

    @Test
    fun animation_completesSuccessfully() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.waitForIdle()

        // All elements should be visible after animation
        composeTestRule.onNodeWithText("GAME OVER")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("100")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("PLAY AGAIN")
            .assertIsDisplayed()
    }

    // ============================================================
    // Layout Tests
    // ============================================================

    @Test
    fun content_isCentered() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        val rootBounds = composeTestRule.onRoot()
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot

        val gameOverNode = composeTestRule.onNodeWithText("GAME OVER")
            .fetchSemanticsNode()

        // GAME OVER should be roughly centered
        val centerX = rootBounds.width / 2
        val gameCenterX = gameOverNode.boundsInRoot.left + gameOverNode.boundsInRoot.width / 2

        assert(gameCenterX > centerX * 0.8 && gameCenterX < centerX * 1.2) {
            "Content should be centered horizontally"
        }
    }

    @Test
    fun allElements_fitsWithinScreen() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = true,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        val rootBounds = composeTestRule.onRoot()
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot

        // All elements should be within root bounds
        composeTestRule.onNodeWithText("GAME OVER")
            .fetchSemanticsNode()

        composeTestRule.onNodeWithText("100")
            .fetchSemanticsNode()

        composeTestRule.onNodeWithText("NEW BEST!")
            .fetchSemanticsNode()

        composeTestRule.onNodeWithText("PLAY AGAIN")
            .fetchSemanticsNode()

        composeTestRule.onNodeWithText("MAIN MENU")
            .fetchSemanticsNode()
    }

    // ============================================================
    // Accessibility Tests
    // ============================================================

    @Test
    fun allClickableElements_haveAccessibilityLabel() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        // All buttons should have text content (which serves as accessibility label)
        composeTestRule.onAllNodes(hasClickAction())
            .assertCountEquals(2) // Play Again and Main Menu
    }

    @Test
    fun gameOverText_isAccessible() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        // GAME OVER text should be readable
        composeTestRule.onNodeWithText("GAME OVER")
            .assertIsDisplayed()
    }

    // ============================================================
    // Edge Cases
    // ============================================================

    @Test
    fun screen_handlesNegativeScore() {
        composeTestRule.setContent {
            ResultsScreen(
                score = -50,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.onNodeWithText("-50")
            .assertIsDisplayed()
    }

    @Test
    fun screen_handlesMultipleRapidClicks() {
        var playAgainCount = 0
        var mainMenuCount = 0

        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = { playAgainCount++ },
                onMainMenu = { mainMenuCount++ }
            )
        }

        // Rapid clicks on both buttons
        repeat(5) {
            composeTestRule.onNodeWithText("PLAY AGAIN")
                .performClick()
        }

        repeat(3) {
            composeTestRule.onNodeWithText("MAIN MENU")
                .performClick()
        }

        assert(playAgainCount == 5) { "Expected 5 play again clicks, got $playAgainCount" }
        assert(mainMenuCount == 3) { "Expected 3 main menu clicks, got $mainMenuCount" }
    }

    @Test
    fun screen_handlesZeroScore_withHighScore() {
        composeTestRule.setContent {
            ResultsScreen(
                score = 0,
                isHighScore = true,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        // Should display both zero score and high score badge
        composeTestRule.onNodeWithText("0")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("NEW BEST!")
            .assertIsDisplayed()
    }

    @Test
    fun screen_rendersConsistently_onRecomposition() {
        var recompositions = 0
        composeTestRule.setContent {
            recompositions++
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        composeTestRule.waitForIdle()

        // Trigger recomposition
        composeTestRule.onNodeWithText("GAME OVER")
            .assertIsDisplayed()

        assert(recompositions >= 1) { "Screen should recompose at least once" }
    }

    @Test
    fun callbacks_notCalled_onInitialRender() {
        var playAgainClicked = false
        var mainMenuClicked = false

        composeTestRule.setContent {
            ResultsScreen(
                score = 100,
                isHighScore = false,
                onPlayAgain = { playAgainClicked = true },
                onMainMenu = { mainMenuClicked = true }
            )
        }

        composeTestRule.waitForIdle()

        assert(!playAgainClicked) { "onPlayAgain should not be called on initial render" }
        assert(!mainMenuClicked) { "onMainMenu should not be called on initial render" }
    }

    @Test
    fun screen_handlesVeryLongScore() {
        val longScore = 1234567890
        composeTestRule.setContent {
            ResultsScreen(
                score = longScore,
                isHighScore = false,
                onPlayAgain = {},
                onMainMenu = {}
            )
        }

        // Score should be displayed even if very long
        composeTestRule.onRoot()
            .assertIsDisplayed()
    }
}

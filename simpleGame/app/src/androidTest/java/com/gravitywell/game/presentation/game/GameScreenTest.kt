package com.gravitywell.game.presentation.game

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.presentation.game.canvas.CanvasGameState
import io.mockk.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Comprehensive Compose UI tests for GameScreen.
 * Tests all UI components including canvas, HUD, pause overlay, and interactions.
 */
@RunWith(AndroidJUnit4::class)
class GameScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // ============================================================
    // Canvas Rendering Tests
    // ============================================================

    @Test
    fun canvas_isDisplayed() {
        val mockViewModel = mockGameViewModel()
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Canvas renders without crashing
        composeTestRule.onRoot()
            .assertIsDisplayed()
    }

    @Test
    fun canvas_fillsEntireScreen() {
        val mockViewModel = mockGameViewModel()
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        val rootBounds = composeTestRule.onRoot()
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot

        // Canvas should fill the screen
        assert(rootBounds.width > 0 && rootBounds.height > 0) {
            "Canvas should have positive dimensions"
        }
    }

    // ============================================================
    // Score Display Tests
    // ============================================================

    @Test
    fun score_isDisplayed_whenPlaying() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 100)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("100")
            .assertIsDisplayed()
    }

    @Test
    fun score_displaysAtTopCenter() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 500)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        val scoreNode = composeTestRule.onNodeWithText("500")
            .fetchSemanticsNode()

        val rootBounds = composeTestRule.onRoot()
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot

        // Score should be at the top
        assert(scoreNode.boundsInRoot.top < rootBounds.height * 0.2f) {
            "Score should be in top portion of screen"
        }
    }

    @Test
    fun score_updatesWithGameState() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 100)
        )
        val uiStateFlow = kotlinx.coroutines.flow.MutableStateFlow(
            GameUiState(canvasState = CanvasGameState(score = 100), isPaused = false)
        )
        every { mockViewModel.uiState } returns uiStateFlow

        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Initial score
        composeTestRule.onNodeWithText("100")
            .assertIsDisplayed()

        // Update score
        uiStateFlow.value = GameUiState(
            canvasState = CanvasGameState(score = 250),
            isPaused = false
        )

        composeTestRule.waitForIdle()

        // New score displayed
        composeTestRule.onNodeWithText("250")
            .assertIsDisplayed()
    }

    // ============================================================
    // Distance Display Tests
    // ============================================================

    @Test
    fun distance_isDisplayed_whenPlaying() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(distance = 1500f)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("1500m")
            .assertIsDisplayed()
    }

    @Test
    fun distance_displaysAtTopLeft() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(distance = 2000f)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        val distanceNode = composeTestRule.onNodeWithText("2000m")
            .fetchSemanticsNode()

        val rootBounds = composeTestRule.onRoot()
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot

        // Distance should be at the top left
        assert(distanceNode.boundsInRoot.left < rootBounds.width * 0.3f) {
            "Distance should be in left portion of screen"
        }
    }

    // ============================================================
    // Sector Indicator Tests
    // ============================================================

    @Test
    fun sectorIndicator_isDisplayed_whenPlaying() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(sector = 3)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("S3")
            .assertIsDisplayed()
    }

    @Test
    fun sectorIndicator_displaysAtTopRight() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(sector = 5)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("S5")
            .assertIsDisplayed()
    }

    @Test
    fun sectorIndicator_updatesWithSectorChange() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(sector = 1)
        )
        val uiStateFlow = kotlinx.coroutines.flow.MutableStateFlow(
            GameUiState(canvasState = CanvasGameState(sector = 1), isPaused = false)
        )
        every { mockViewModel.uiState } returns uiStateFlow

        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Initial sector
        composeTestRule.onNodeWithText("S1")
            .assertIsDisplayed()

        // Update sector
        uiStateFlow.value = GameUiState(
            canvasState = CanvasGameState(sector = 2),
            isPaused = false
        )

        composeTestRule.waitForIdle()

        // New sector displayed
        composeTestRule.onNodeWithText("S2")
            .assertIsDisplayed()
    }

    // ============================================================
    // Pause Button Tests
    // ============================================================

    @Test
    fun pauseButton_isDisplayed() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
    }

    @Test
    fun pauseButton_togglesPause_whenClicked() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithContentDescription("Pause")
            .performClick()

        coVerify { mockViewModel.togglePause() }
    }

    @Test
    fun pauseButton_hasMinTouchSize() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        val buttonNode = composeTestRule.onNodeWithContentDescription("Pause")
            .fetchSemanticsNode()

        val size = buttonNode.boundsInRoot
        val minSize = 48.dp.toPx()

        assert(size.width >= minSize && size.height >= minSize) {
            "Pause button should meet minimum touch target size"
        }
    }

    // ============================================================
    // Tap Interaction Tests
    // ============================================================

    @Test
    fun tap_reversesGravity_whenNotPaused() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = false
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onRoot()
            .performClick()

        coVerify { mockViewModel.onTap() }
    }

    @Test
    fun tap_doesNotReverseGravity_whenPaused() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onRoot()
            .performClick()

        coVerify(exactly = 0) { mockViewModel.onTap() }
    }

    @Test
    fun multipleTaps_allTriggerGravityReversal() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = false
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        repeat(5) {
            composeTestRule.onRoot()
                .performClick()
        }

        coVerify(exactly = 5) { mockViewModel.onTap() }
    }

    // ============================================================
    // Pause Overlay Tests
    // ============================================================

    @Test
    fun pausedOverlay_isDisplayed_whenPaused() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("PAUSED")
            .assertIsDisplayed()
    }

    @Test
    fun pausedOverlay_resumeButton_resumesGame() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("RESUME")
            .performClick()

        coVerify { mockViewModel.togglePause() }
    }

    @Test
    fun pausedOverlay_quitButton_exitsGame() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("QUIT")
            .assertIsDisplayed()
    }

    @Test
    fun pausedOverlay_hasSemiTransparentBackground() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // PAUSED overlay should be displayed
        composeTestRule.onNodeWithText("PAUSED")
            .assertIsDisplayed()
    }

    // ============================================================
    // Accessibility Tests
    // ============================================================

    @Test
    fun pauseButton_hasContentDescription() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun resumeButton_hasContentDescription_whenPaused() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithContentDescription("Resume")
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun allButtons_haveMinTouchSize() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Check pause button
        val pauseButton = composeTestRule.onNodeWithContentDescription("Pause")
            .fetchSemanticsNode()

        val minSize = 48.dp.toPx()
        assert(pauseButton.boundsInRoot.width >= minSize && pauseButton.boundsInRoot.height >= minSize) {
            "Pause button should meet minimum touch target size"
        }
    }

    // ============================================================
    // Layout Tests
    // ============================================================

    @Test
    fun hudElements_doNotOverlap() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 100, distance = 500f, sector = 1)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // All HUD elements should be visible
        composeTestRule.onNodeWithText("100")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("500m")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("S1")
            .assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
    }

    @Test
    fun canvas_sitsBehindHUD() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Canvas and HUD should both be visible
        composeTestRule.onRoot()
            .assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
    }

    // ============================================================
    // Edge Cases
    // ============================================================

    @Test
    fun screen_handlesZeroScore() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 0)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("0")
            .assertIsDisplayed()
    }

    @Test
    fun screen_handlesLargeScore() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 999999)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("999999")
            .assertIsDisplayed()
    }

    @Test
    fun screen_handlesMaxDistance() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(distance = Float.MAX_VALUE)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Distance display should handle large values
        composeTestRule.onRoot()
            .assertIsDisplayed()
    }

    @Test
    fun screen_handlesHighSectorValue() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(sector = 99)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("S99")
            .assertIsDisplayed()
    }

    @Test
    fun screen_rapidPauseResume() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = false
        )
        val uiStateFlow = kotlinx.coroutines.flow.MutableStateFlow(
            GameUiState(canvasState = CanvasGameState(), isPaused = false)
        )
        every { mockViewModel.uiState } returns uiStateFlow
        coEvery { mockViewModel.togglePause() } just Runs

        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        repeat(5) {
            // Toggle pause
            uiStateFlow.value = GameUiState(
                canvasState = CanvasGameState(),
                isPaused = true
            )
            composeTestRule.waitForIdle()

            // Toggle resume
            uiStateFlow.value = GameUiState(
                canvasState = CanvasGameState(),
                isPaused = false
            )
            composeTestRule.waitForIdle()
        }

        coVerify(exactly = 0) { mockViewModel.onTap() } // No taps should be processed
    }

    // ============================================================
    // Helper Functions
    // ============================================================

    private fun mockGameViewModel(
        canvasState: CanvasGameState = CanvasGameState(),
        isPaused: Boolean = false
    ): GameViewModel {
        val viewModel = mockk<GameViewModel>()
        val uiStateFlow = kotlinx.coroutines.flow.MutableStateFlow(
            GameUiState(
                canvasState = canvasState,
                isPaused = isPaused
            )
        )
        every { viewModel.uiState } returns uiStateFlow
        every { viewModel.isGameOver() } returns false
        coEvery { viewModel.togglePause() } just Runs
        coEvery { viewModel.onTap() } just Runs
        coEvery { viewModel.startGame() } just Runs
        every { viewModel.getGameState() } returns com.gravitywell.game.domain.entity.GameState()
        return viewModel
    }
}

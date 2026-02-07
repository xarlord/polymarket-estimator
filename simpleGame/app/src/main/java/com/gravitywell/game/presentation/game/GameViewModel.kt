package com.gravitywell.game.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gravitywell.game.domain.usecase.*
import com.gravitywell.game.presentation.game.canvas.CanvasGameState
import com.gravitywell.game.presentation.game.canvas.GameLoopManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI State for the Game screen.
 */
data class GameUiState(
    val canvasState: CanvasGameState = CanvasGameState(),
    val isPaused: Boolean = false,
    val isHighScore: Boolean = false
)

/**
 * ViewModel for the Game screen.
 * Manages game loop and state using GameLoopManager.
 */
@HiltViewModel
class GameViewModel @Inject constructor(
    private val gamePhysicsUseCase: GamePhysicsUseCase,
    private val repository: com.gravitywell.game.domain.repository.GameRepository,
    private val endGameUseCase: EndGameUseCase
) : ViewModel() {

    private val gameLoopManager = GameLoopManager(gamePhysicsUseCase, repository)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        // Observe game loop manager state
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(16) // ~60 FPS UI update
                updateUiState()
            }
        }
    }

    fun startGame() {
        viewModelScope.launch {
            gameLoopManager.start()
        }
    }

    fun onTap() {
        viewModelScope.launch {
            gameLoopManager.onTap()
        }
    }

    fun togglePause() {
        gameLoopManager.togglePause()
    }

    private fun updateUiState() {
        _uiState.value = GameUiState(
            canvasState = gameLoopManager.canvasState,
            isPaused = gameLoopManager.isPaused
        )
    }

    fun getGameState() = gameLoopManager.getGameState()

    fun isGameOver() = gameLoopManager.isGameOver()

    override fun onCleared() {
        super.onCleared()
        gameLoopManager.stop()
    }
}

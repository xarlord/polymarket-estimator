package com.gravitywell.game.domain.usecase

import com.gravitywell.game.domain.entity.GameState
import com.gravitywell.game.domain.entity.GameStatus
import com.gravitywell.game.domain.repository.GameRepository
import javax.inject.Inject

/**
 * Use case for resetting the game to initial state.
 */
class ResetGameUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Resets game and returns new initial state.
     */
    suspend operator fun invoke(): GameState {
        return repository.resetGame()
    }
}

/**
 * Use case for starting the game.
 */
class StartGameUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Transitions game from READY to PLAYING state.
     */
    suspend operator fun invoke(currentState: GameState): GameState {
        return currentState.copy(
            status = GameStatus.PLAYING,
            gameTimeMillis = 0L
        ).also { repository.updateGameState(it) }
    }
}

/**
 * Use case for pausing the game.
 */
class PauseGameUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Transitions game from PLAYING to PAUSED state.
     */
    suspend operator fun invoke(currentState: GameState): GameState {
        return currentState.copy(
            status = GameStatus.PAUSED
        ).also { repository.updateGameState(it) }
    }
}

/**
 * Use case for resuming the game.
 */
class ResumeGameUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Transitions game from PAUSED to PLAYING state.
     */
    suspend operator fun invoke(currentState: GameState): GameState {
        return currentState.copy(
            status = GameStatus.PLAYING
        ).also { repository.updateGameState(it) }
    }
}

/**
 * Use case for ending the game.
 */
class EndGameUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Transitions game to GAME_OVER state and saves score if high score.
     * Returns updated state with high score flag.
     */
    suspend operator fun invoke(
        currentState: GameState,
        isNewHighScore: Boolean
    ): GameState {
        val newState = currentState.copy(
            status = GameStatus.GAME_OVER
        )

        repository.updateGameState(newState)

        if (isNewHighScore) {
            repository.saveHighScore(currentState.score)
        }

        return newState
    }
}

package com.gravitywell.game.domain.usecase

import com.gravitywell.game.domain.entity.GameState
import com.gravitywell.game.domain.entity.GravityDirection
import com.gravitywell.game.domain.repository.GameRepository
import javax.inject.Inject

/**
 * Use case for handling player tap to reverse gravity.
 */
class GravityReversalUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Reverses gravity direction for the particle.
     * Returns updated game state.
     */
    suspend operator fun invoke(currentState: GameState): GameState {
        if (!currentState.isPlaying) return currentState

        val newState = currentState.copy(
            particle = currentState.particle.reverseGravity()
        )

        repository.updateGameState(newState)
        return newState
    }
}

/**
 * Use case for applying boost charge.
 */
class BoostUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Applies boost power to particle in current gravity direction.
     */
    suspend operator fun invoke(currentState: GameState): GameState {
        if (!currentState.isPlaying) return currentState

        val particle = currentState.particle
        val boostDirection = when (particle.gravityDirection) {
            GravityDirection.UP -> -1
            GravityDirection.DOWN -> 1
        }

        val newParticle = particle.copy(
            velocityY = particle.velocityY + (boostDirection * Particle.BOOST_POWER * 100)
        )

        val newState = currentState.copy(particle = newParticle)
        repository.updateGameState(newState)
        return newState
    }

    private companion object {
        const val Particle = com.gravitywell.game.domain.entity.Particle
    }
}

package com.gravitywell.game.domain.usecase

import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.repository.GameRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case for updating game physics each frame.
 * Handles gravity application, collision detection, and scoring.
 */
class GamePhysicsUseCase @Inject constructor(
    private val repository: GameRepository,
    private val obstacleGenerator: ObstacleGeneratorUseCase
) {
    /**
     * Updates game state for one frame of deltaTime seconds.
     * Returns updated state or null if game should end.
     */
    suspend operator fun invoke(
        currentState: GameState,
        deltaTime: Float,
        screenWidth: Float,
        screenHeight: Float
    ): GameState? {
        if (!currentState.isPlaying) return currentState

        // Apply gravity to particle
        var particle = currentState.particle.applyGravity(deltaTime)

        // Apply gravity well forces
        for (well in currentState.gravityWells) {
            val (fx, fy) = well.calculateForce(particle.x, particle.y)
            particle = particle.copy(
                velocityX = particle.velocityX + fx * deltaTime,
                velocityY = particle.velocityY + fy * deltaTime
            )
        }

        // Apply velocity
        particle = particle.applyVelocity(deltaTime)

        // Update distance
        val newDistance = currentState.distance + (kotlin.math.abs(particle.velocityY) * deltaTime / 100f)

        // Check collisions
        var collidedObstacle: Obstacle? = null
        for (obstacle in currentState.obstacles) {
            if (obstacle.isColliding(particle)) {
                collidedObstacle = obstacle
                break
            }
        }

        // Check gravity well collisions
        var collidedWell: GravityWell? = null
        for (well in currentState.gravityWells) {
            if (well.isColliding(particle)) {
                collidedWell = well
                break
            }
        }

        val newState = when {
            // Check if out of bounds (game over)
            particle.isOutOfBounds(screenWidth, screenHeight) -> null

            // Check obstacle collision (game over)
            collidedObstacle != null -> null

            // Check gravity well collision (bonus points)
            collidedWell != null -> {
                currentState.copy(
                    particle = particle,
                    distance = newDistance,
                    score = currentState.score + SCORE_GRAVITY_WELL,
                    particlesCollected = currentState.particlesCollected + 1,
                    gravityWells = currentState.gravityWells.remove(collidedWell)
                )
            }

            // Normal update
            else -> {
                currentState.copy(
                    particle = particle,
                    distance = newDistance,
                    score = currentState.score + (SCORE_PER_SECOND * deltaTime).toInt(),
                    gameTimeMillis = currentState.gameTimeMillis + (deltaTime * 1000).toLong()
                )
            }
        }

        // Generate new obstacles based on distance
        val finalState = newState?.let { generateContent(it) }

        return finalState?.also { repository.updateGameState(it) }
    }

    private suspend fun generateContent(state: GameState): GameState {
        // Generate new obstacles every distance threshold
        val nextObstacleDistance = ((state.distance / DISTANCE_BETWEEN_OBSTACLES).toInt() + 1) * DISTANCE_BETWEEN_OBSTACLES

        return if (state.distance >= nextObstacleDistance - OBSTACLE_SPAWN_BUFFER) {
            val newObstacles = obstacleGenerator.generateForDistance(nextObstacleDistance)
            state.copy(
                obstacles = state.obstacles.addAll(newObstacles)
            )
        } else {
            state
        }
    }

    private companion object {
        const val SCORE_GRAVITY_WELL = 50
        const val SCORE_PER_SECOND = 10
        const val DISTANCE_BETWEEN_OBSTACLES = 500f
        const val OBSTACLE_SPAWN_BUFFER = 100f
    }
}

/**
 * Use case for generating obstacles and gravity wells procedurally.
 */
class ObstacleGeneratorUseCase @Inject constructor(
    private val repository: GameRepository
) {
    /**
     * Generates obstacles for a given distance point.
     */
    suspend operator fun invoke(distance: Float): List<Obstacle> {
        return generateForDistance(distance)
    }

    internal fun generateForDistance(distance: Float): List<Obstacle> {
        val obstacles = mutableListOf<Obstacle>()
        val sector = (distance / SECTOR_DISTANCE).toInt() + 1
        val difficulty = calculateDifficulty(sector)

        // Generate 1-3 obstacles based on difficulty
        val count = when {
            difficulty < 0.3f -> 1
            difficulty < 0.6f -> 2
            else -> 3
        }

        repeat(count) { index ->
            val xPos = POSITION_OPTIONS.random() * distance
            val yPos = calculateYPosition(distance, index, count)

            obstacles.add(
                Obstacle(
                    id = "obstacle_${distance.toInt()}_$index",
                    x = xPos,
                    y = yPos,
                    width = BASE_WIDTH + (difficulty * 100f),
                    height = BASE_HEIGHT + (difficulty * 50f),
                    type = if (difficulty > 0.7f) ObstacleType.MOVING else ObstacleType.STATIC
                )
            )
        }

        return obstacles
    }

    private fun calculateDifficulty(sector: Int): Float {
        return (sector.toFloat() / MAX_SECTOR).coerceAtMost(1f)
    }

    private fun calculateYPosition(distance: Float, index: Int, total: Int): Float {
        val spacing = SCREEN_WIDTH / (total + 1)
        return spacing * (index + 1)
    }

    private companion object {
        const val SECTOR_DISTANCE = 2000f
        const val MAX_SECTOR = 50f
        const val BASE_WIDTH = 100f
        const val BASE_HEIGHT = 100f
        const val SCREEN_WIDTH = 1080f
        val POSITION_OPTIONS = listOf(0.3f, 0.5f, 0.7f)
    }
}

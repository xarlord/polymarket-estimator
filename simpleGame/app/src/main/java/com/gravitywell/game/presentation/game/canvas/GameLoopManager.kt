package com.gravitywell.game.presentation.game.canvas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gravitywell.game.domain.entity.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

/**
 * Manages the game loop at 60fps.
 * Handles physics updates and canvas state synchronization.
 */
class GameLoopManager(
    private val physicsUseCase: com.gravitywell.game.domain.usecase.GamePhysicsUseCase,
    private val repository: com.gravitywell.game.domain.repository.GameRepository
) {
    private val frameChannel = Channel<Unit>(Channel.RENDEZVOUS)
    private val effectManager = ParticleEffectManager()

    private var lastFrameTime = 0L
    private var accumulator = 0f

    var canvasState by mutableStateOf(CanvasGameState())
        private set

    var isRunning by mutableStateOf(false)
        private set

    var isPaused by mutableStateOf(false)
        private set

    private var currentGameState = GameState()
        set(value) {
            field = value
            updateCanvasState()
        }

    /**
     * Starts the game loop.
     */
    suspend fun start() {
        if (isRunning) return

        isRunning = true
        isPaused = false
        lastFrameTime = System.currentTimeMillis()
        accumulator = 0f

        // Initialize game state
        currentGameState = repository.resetGame()
        currentGameState = currentGameState.copy(status = GameStatus.PLAYING)

        // Start frame loop
        runFrameLoop()
    }

    /**
     * Stops the game loop.
     */
    fun stop() {
        isRunning = false
        frameChannel.close()
        effectManager.clear()
    }

    /**
     * Pauses or resumes the game.
     */
    fun togglePause() {
        isPaused = !isPaused
        if (!isPaused) {
            lastFrameTime = System.currentTimeMillis()
        }
    }

    /**
     * Handles player tap to reverse gravity.
     */
    suspend fun onTap() {
        if (!isRunning || isPaused) return

        val useCase = com.gravitywell.game.domain.usecase.GravityReversalUseCase(repository)
        currentGameState = useCase(currentGameState)
    }

    /**
     * Main frame loop running at target FPS.
     */
    private suspend fun runFrameLoop() {
        while (isRunning) {
            frameChannel.receiveOrWait()

            if (!isPaused) {
                val currentTime = System.currentTimeMillis()
                val deltaTime = (currentTime - lastFrameTime) / 1000f
                lastFrameTime = currentTime

                // Clamp delta time to prevent huge jumps
                val clampedDelta = deltaTime.coerceAtMost(MAX_DELTA_TIME)

                // Fixed time step accumulator
                accumulator += clampedDelta

                while (accumulator >= FIXED_TIME_STEP) {
                    updatePhysics(FIXED_TIME_STEP)
                    accumulator -= FIXED_TIME_STEP
                }

                // Update effects with actual delta
                effectManager.update(clampedDelta)
                updateCanvasState()

                // Schedule next frame
                kotlinx.coroutines.delay(FRAME_DELAY)
            } else {
                lastFrameTime = System.currentTimeMillis()
                kotlinx.coroutines.delay(FRAME_DELAY)
            }
        }
    }

    /**
     * Updates game physics.
     */
    private suspend fun updatePhysics(deltaTime: Float) {
        val screenWidth = 1080f
        val screenHeight = 2340f

        val previousState = currentGameState
        val newState = physicsUseCase(
            currentGameState,
            deltaTime,
            screenWidth,
            screenHeight
        )

        if (newState == null) {
            // Game over
            currentGameState = currentGameState.copy(status = GameStatus.GAME_OVER)
            triggerGameOverEffects(previousState)
        } else {
            // Check for events to trigger effects
            checkForEvents(previousState, newState)
            currentGameState = newState

            // Add trail point
            effectManager.addTrailPoint(newState.particle.x, newState.particle.y)
        }
    }

    /**
     * Checks for game events that trigger visual effects.
     */
    private fun checkForEvents(previous: GameState, current: GameState) {
        // Check for gravity well collection
        val previousWellCount = previous.gravityWells.size
        val currentWellCount = current.gravityWells.size
        if (currentWellCount < previousWellCount) {
            effectManager.addCollectibleSpark(current.particle.x, current.particle.y)
            effectManager.addGravityWellPulse(
                GravityWell(
                    id = "pulse",
                    x = current.particle.x,
                    y = current.particle.y,
                    type = GravityWellType.ATTRACT
                )
            )
            triggerScreenShake(MEDIUM_SHAKE)
            triggerFlash(0.1f)
        }

        // Check for collectibles (if implemented in state)
        if (current.particlesCollected > previous.particlesCollected) {
            effectManager.addScorePopup(current.particle.x, current.particle.y, 50)
        }

        // Check for streak milestones
        if (current.streak >= 10 && previous.streak < 10) {
            effectManager.addConfetti(current.particle.x, current.particle.y)
            triggerScreenShake(LIGHT_SHAKE)
        }
    }

    /**
     * Triggers game over effects.
     */
    private fun triggerGameOverEffects(state: GameState) {
        if (state.score > 0) {
            effectManager.addConfetti(540f, 1170f)
        }
    }

    /**
     * Updates canvas state from game state and effects.
     */
    private fun updateCanvasState() {
        canvasState = CanvasGameState(
            particle = currentGameState.particle,
            gravityWells = currentGameState.gravityWells.toList(),
            obstacles = currentGameState.obstacles.toList(),
            collectibles = emptyList(), // Would be populated from game state
            particleTrail = effectManager.getTrail(),
            score = currentGameState.score,
            distance = currentGameState.distance,
            sector = currentGameState.sector,
            streak = currentGameState.streak,
            gameTimeMillis = currentGameState.gameTimeMillis,
            screenShakeIntensity = canvasState.screenShakeIntensity,
            flashAlpha = canvasState.flashAlpha,
            particles = effectManager.update(0f) // Particles updated in loop
        )

        // Decay effects
        if (canvasState.screenShakeIntensity > 0f) {
            canvasState = canvasState.copy(
                screenShakeIntensity = (canvasState.screenShakeIntensity - SHAKE_DECAY).coerceAtLeast(0f)
            )
        }

        if (canvasState.flashAlpha > 0f) {
            canvasState = canvasState.copy(
                flashAlpha = (canvasState.flashAlpha - FLASH_DECAY).coerceAtLeast(0f)
            )
        }
    }

    /**
     * Triggers screen shake effect.
     */
    private fun triggerScreenShake(intensity: Float) {
        canvasState = canvasState.copy(screenShakeIntensity = intensity)
    }

    /**
     * Triggers flash effect.
     */
    private fun triggerFlash(alpha: Float) {
        canvasState = canvasState.copy(flashAlpha = alpha)
    }

    /**
     * Gets current game state.
     */
    fun getGameState(): GameState = currentGameState

    /**
     * Checks if game is over.
     */
    fun isGameOver(): Boolean = currentGameState.status == GameStatus.GAME_OVER

    companion object {
        const val TARGET_FPS = 60
        const val FRAME_DELAY = 1000L / TARGET_FPS
        const val FIXED_TIME_STEP = 1f / TARGET_FPS
        const val MAX_DELTA_TIME = 0.1f

        const val LIGHT_SHAKE = 5f
        const val MEDIUM_SHAKE = 10f
        const val HEAVY_SHAKE = 20f

        const val SHAKE_DECAY = 100f // per second
        const val FLASH_DECAY = 2f // per second
    }
}

/**
 * Extension to receive from channel or wait for send.
 */
private suspend fun <T> Channel<T>.receiveOrWait(): T {
    return if (isEmpty) {
        kotlinx.coroutines.delay(16)
        tryReceive().getOrNull() ?: throw kotlinx.coroutines.CancellationException()
    } else {
        receive()
    }
}

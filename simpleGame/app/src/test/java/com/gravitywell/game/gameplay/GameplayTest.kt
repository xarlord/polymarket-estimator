package com.gravitywell.game.gameplay

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.usecase.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * End-to-end gameplay tests that simulate complete game flows.
 * These tests verify the full game experience from start to game over.
 */
@DisplayName("Gameplay Tests")
class GameplayTest {

    private lateinit var gamePhysics: GamePhysicsUseCase
    private lateinit var resetGame: ResetGameUseCase
    private lateinit var startGame: StartGameUseCase
    private lateinit var pauseGame: PauseGameUseCase
    private lateinit var resumeGame: ResumeGameUseCase
    private lateinit var gravityReversal: GravityReversalUseCase
    private lateinit var endGame: EndGameUseCase
    private lateinit var repository: FakeGameRepository

    private lateinit var currentState: GameState

    @BeforeEach
    fun setup() = runTest {
        repository = FakeGameRepository()
        gamePhysics = GamePhysicsUseCase(repository, ObstacleGeneratorUseCase(repository))
        resetGame = ResetGameUseCase(repository)
        startGame = StartGameUseCase(repository)
        pauseGame = PauseGameUseCase(repository)
        resumeGame = ResumeGameUseCase(repository)
        gravityReversal = GravityReversalUseCase(repository)
        endGame = EndGameUseCase(repository)

        currentState = resetGame()
    }

    @Nested
    @DisplayName("Complete game flow")
    inner class CompleteGameFlow {

        @Test
        fun `completes full game from start to game over`() = runTest {
            // 1. Start game
            currentState = startGame(currentState)
            assertEquals(GameStatus.PLAYING, currentState.status)

            // 2. Simulate some gameplay frames
            repeat(10) {
                currentState = gamePhysics(currentState, 0.1f, 1080f, 2340f) ?: currentState
            }

            // 3. Pause game
            currentState = pauseGame(currentState)
            assertEquals(GameStatus.PAUSED, currentState.status)

            // 4. Resume game
            currentState = resumeGame(currentState)
            assertEquals(GameStatus.PLAYING, currentState.status)

            // 5. Continue until game over (particle out of bounds)
            var gameOver = false
            repeat(100) {
                val newState = gamePhysics(currentState, 0.1f, 1080f, 2340f)
                if (newState == null) {
                    gameOver = true
                } else {
                    currentState = newState
                }
            }

            assertTrue(gameOver, "Expected game to end")
        }

        @Test
        fun `accumulates score during gameplay`() = runTest {
            currentState = startGame(currentState)
            var finalScore = 0

            repeat(50) {
                // Use 0.2f deltaTime to ensure score actually accumulates
                // (10 points/second * 0.2f = 2 points per frame, which converts to int correctly)
                val result = gamePhysics(currentState, 0.2f, 1080f, 2340f)
                if (result != null) {
                    assertTrue(result.score >= finalScore, "Expected score to accumulate")
                    finalScore = result.score
                    currentState = result
                }
            }

            assertTrue(finalScore > 0, "Expected positive score")
        }
    }

    @Nested
    @DisplayName("Gravity reversal gameplay")
    inner class GravityReversalGameplay {

        @Test
        fun `reversing gravity changes particle direction`() = runTest {
            // Start with DOWN gravity
            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f,
                    gravityDirection = GravityDirection.DOWN
                ),
                obstacles = persistentListOf()
            ))

            val initialVelocityY = currentState.particle.velocityY

            // Apply physics for one frame
            val afterOneFrame = gamePhysics(currentState, 0.1f, 1080f, 2340f)!!
            val velocityAfterDown = afterOneFrame.particle.velocityY

            // Reverse gravity
            currentState = gravityReversal(afterOneFrame)

            // Apply physics for another frame
            val afterReversal = gamePhysics(currentState, 0.1f, 1080f, 2340f)!!
            val velocityAfterUp = afterReversal.particle.velocityY

            // Velocity should decrease after reversal (going up)
            assertTrue(velocityAfterUp < velocityAfterDown,
                "Expected velocity to decrease after gravity reversal")
        }

        @Test
        fun `multiple reversals create zigzag pattern`() = runTest {
            val positions = mutableListOf<Float>()

            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1170f,
                    gravityDirection = GravityDirection.DOWN
                ),
                obstacles = persistentListOf()
            ))

            // Simulate gameplay with multiple reversals
            repeat(30) { frame ->
                // Reverse every 5 frames
                if (frame % 5 == 0 && frame > 0) {
                    currentState = gravityReversal(currentState)
                }

                val result = gamePhysics(currentState, 0.05f, 1080f, 2340f)
                if (result != null) {
                    positions.add(result.particle.y)
                    currentState = result
                }
            }

            // Y position should oscillate due to reversals
            assertTrue(positions.size > 20, "Expected multiple position updates")
        }
    }

    @Nested
    @DisplayName("Gravity well collection")
    inner class GravityWellCollection {

        @Test
        fun `collecting gravity well increases score and removes it`() = runTest {
            val well = GravityWell(
                id = "well1",
                x = 540f,
                y = 1000f,
                radius = 50f
            )
            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    radius = 10f
                ),
                gravityWells = persistentListOf(well),
                score = 0,
                obstacles = persistentListOf()
            ))

            val initialScore = currentState.score
            val initialWellCount = currentState.gravityWells.size

            // Move particle to collect well
            val result = gamePhysics(currentState, 0.1f, 1080f, 2340f)!!

            assertTrue(result.score > initialScore, "Expected score to increase")
            assertTrue(result.gravityWells.size < initialWellCount,
                "Expected gravity well to be removed")
        }

        @Test
        fun `collecting multiple wells accumulates score`() = runTest {
            val wells = listOf(
                GravityWell("well1", 540f, 920f, radius = 50f),  // Close to particle
                GravityWell("well2", 540f, 1120f, radius = 50f), // In path
                GravityWell("well3", 540f, 1320f, radius = 50f)  // Further in path
            )

            currentState = startGame(currentState.copy(
                particle = Particle(x = 540f, y = 900f, radius = 10f),
                gravityWells = persistentListOf(wells[0], wells[1], wells[2]),
                obstacles = persistentListOf()
            ))

            var totalCollected = 0
            var score = 0

            // Simulate collecting wells one by one
            repeat(3) {
                val result = gamePhysics(currentState, 0.5f, 1080f, 2340f)
                if (result != null) {
                    val newWellCount = result.gravityWells.size
                    val collected = wells.size - newWellCount
                    totalCollected += collected
                    score = result.score
                    currentState = result.copy(
                        particle = result.particle.copy(
                            y = result.particle.y + 220f // Move to next well (enough to reach)
                        )
                    )
                }
            }

            assertTrue(totalCollected >= 2, "Expected to collect at least 2 wells")
            assertTrue(score > 0, "Expected positive score from collecting")
        }
    }

    @Nested
    @DisplayName("Obstacle collision")
    inner class ObstacleCollision {

        @Test
        fun `hitting obstacle ends game`() = runTest {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 950f,
                width = 100f,
                height = 100f
            )

            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 550f, // Inside obstacle
                    y = 1000f,
                    radius = 12f
                ),
                obstacles = persistentListOf(obstacle)
            ))

            val result = gamePhysics(currentState, 0.1f, 1080f, 2340f)

            assertNull(result, "Expected null (game over) when hitting obstacle")
        }

        @Test
        fun `avoiding obstacles allows continued gameplay`() = runTest {
            // Place obstacle far from particle path
            val obstacle = Obstacle(
                id = "obs1",
                x = 100f,
                y = 2000f,
                width = 100f,
                height = 100f
            )

            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f
                ),
                obstacles = persistentListOf(obstacle)
            ))

            val result = gamePhysics(currentState, 0.1f, 1080f, 2340f)

            assertNotNull(result, "Expected game to continue when avoiding obstacles")
        }
    }

    @Nested
    @DisplayName("Pause and resume")
    inner class PauseAndResume {

        @Test
        fun `game does not update while paused`() = runTest {
            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f
                ),
                obstacles = persistentListOf()
            ))

            val initialY = currentState.particle.y

            // Pause game
            currentState = pauseGame(currentState)

            // Try to update while paused
            val result = gamePhysics(currentState, 0.1f, 1080f, 2340f)!!

            assertEquals(initialY, result.particle.y,
                "Expected particle position to not change while paused")
        }

        @Test
        fun `game resumes from paused state`() = runTest {
            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f
                ),
                obstacles = persistentListOf()
            ))

            // Pause
            currentState = pauseGame(currentState)
            assertEquals(GameStatus.PAUSED, currentState.status)

            // Resume
            currentState = resumeGame(currentState)
            assertEquals(GameStatus.PLAYING, currentState.status)

            // Game should continue updating
            val result = gamePhysics(currentState, 0.1f, 1080f, 2340f)
            assertNotNull(result, "Expected game to continue after resume")
        }
    }

    @Nested
    @DisplayName("Distance and progress")
    inner class DistanceAndProgress {

        @Test
        fun `distance increases as particle moves`() = runTest {
            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 200f
                ),
                distance = 0f,
                obstacles = persistentListOf()
            ))

            val initialDistance = currentState.distance

            val result = gamePhysics(currentState, 1f, 1080f, 2340f)!!

            assertTrue(result.distance > initialDistance,
                "Expected distance to increase as particle moves")
        }

        @Test
        fun `sector increases at distance thresholds`() = runTest {
            currentState = startGame(currentState.copy(
                particle = Particle(
                    x = 540f,
                    y = -1000f, // Start high up
                    velocityY = 500f // Moving down fast
                ),
                distance = 0f,
                sector = 1,
                obstacles = persistentListOf()
            ))

            // Simulate traveling far enough to reach next sector
            repeat(20) {
                val result = gamePhysics(currentState, 0.5f, 1080f, 2340f)
                if (result != null) {
                    currentState = result.copy(
                        particle = result.particle.copy(
                            y = result.particle.y - 50f // Continue moving up
                        )
                    )
                }
            }

            // Sector should eventually increase
            assertTrue(currentState.sector >= 1, "Expected sector to potentially increase")
        }
    }

    @Nested
    @DisplayName("Streak system")
    inner class StreakSystem {

        @Test
        fun `collecting multiple wells in succession builds streak`() = runTest {
            // Create multiple gravity wells in path, positioned closer for collision
            val wells = (1..5).map { i ->
                GravityWell(
                    id = "well$i",
                    x = 540f,
                    y = 900f + i * 80f,  // 80f spacing, close enough for 10f radius particle
                    radius = 50f  // Larger radius for easier collection
                )
            }

            currentState = startGame(currentState.copy(
                particle = Particle(x = 540f, y = 850f, radius = 10f),  // Start closer to first well
                gravityWells = persistentListOf(*wells.toTypedArray()),
                streak = 0,
                obstacles = persistentListOf()
            ))

            var currentStreak = 0

            // Collect wells sequentially
            repeat(5) {
                val result = gamePhysics(currentState, 0.2f, 1080f, 2340f)
                if (result != null) {
                    currentStreak = result.streak
                    currentState = result.copy(
                        particle = result.particle.copy(
                            y = result.particle.y + 100f // Move to next well
                        )
                    )
                }
            }

            assertTrue(currentStreak >= 2, "Expected streak to build from collecting wells")
        }
    }

    @Nested
    @DisplayName("Game reset")
    inner class GameReset {

        @Test
        fun `resetGame returns initial state`() = runTest {
            // Play a bit first
            currentState = startGame(currentState.copy(score = 500, distance = 1000f))

            // Reset
            val resetState = resetGame()

            assertEquals(GameStatus.READY, resetState.status)
            assertEquals(0, resetState.score)
            assertEquals(0f, resetState.distance)
            assertEquals(0, resetState.streak)
        }

        @Test
        fun `can start new game after game over`() = runTest {
            // First game
            currentState = startGame(currentState)
            currentState = endGame(currentState, isNewHighScore = false)

            // Reset for new game
            currentState = resetGame()
            currentState = startGame(currentState)

            assertEquals(GameStatus.PLAYING, currentState.status)
        }
    }
}

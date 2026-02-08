package com.gravitywell.game.domain.usecase

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@DisplayName("GamePhysicsUseCase Tests")
class GamePhysicsUseCaseTest {

    private val repository = FakeGameRepository()
    private val physicsUseCase = GamePhysicsUseCase(repository, ObstacleGeneratorUseCase(repository))

    @Nested
    @DisplayName("updatePhysics")
    inner class UpdatePhysics {

        @Test
        fun `applies gravity to particle velocity`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 0f,
                    gravityDirection = GravityDirection.DOWN
                ),
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            assertTrue(result!!.particle.velocityY > 0, "Expected positive (downward) velocity")
        }

        @Test
        fun `applies upward gravity when direction is UP`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 0f,
                    gravityDirection = GravityDirection.UP
                ),
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            assertTrue(result!!.particle.velocityY < 0, "Expected negative (upward) velocity")
        }

        @Test
        fun `updates particle position based on velocity`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityX = 100f,
                    velocityY = 200f
                ),
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            assertEquals(550f, result!!.particle.x, "Expected x position to increase")
            assertEquals(1020f, result.particle.y, "Expected y position to increase")
        }

        @Test
        fun `increases distance over time`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f
                ),
                distance = 0f,
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 1f, 1080f, 2340f)

            assertNotNull(result)
            assertTrue(result!!.distance > 0, "Expected distance to increase")
        }

        @Test
        fun `returns null when particle goes out of bounds`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = -20f, // Out of bounds
                    y = 1000f
                ),
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNull(result, "Expected null when particle is out of bounds")
        }

        @Test
        fun `returns null when particle hits obstacle`() = runTest {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 950f,
                width = 100f,
                height = 100f
            )
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 550f,
                    y = 1000f, // Inside obstacle
                    radius = 12f
                ),
                obstacles = persistentListOf(obstacle)
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNull(result, "Expected null when particle hits obstacle")
        }

        @Test
        fun `does not update state when game is paused`() = runTest {
            val initialState = GameState(
                status = GameStatus.PAUSED,
                particle = Particle(x = 540f, y = 1000f),
                score = 100
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            assertEquals(100, result!!.score)
            assertEquals(540f, result.particle.x)
        }

        @Test
        fun `generates new obstacles at distance thresholds`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = -1000f, // High up (moving down)
                    velocityY = 500f
                ),
                distance = 450f,
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            // Should generate obstacles for distance 500
            assertTrue(result!!.obstacles.isNotEmpty(), "Expected obstacles to be generated")
        }

        @Test
        fun `clamps velocity to MAX_SPEED`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = Particle.MAX_SPEED - 100f,
                    gravityDirection = GravityDirection.DOWN
                ),
                obstacles = persistentListOf()
            )

            physicsUseCase(initialState, 1f, 1080f, 2340f)

            val currentState = repository.observeGameState().first()
            assertTrue(currentState.particle.velocityY <= Particle.MAX_SPEED,
                "Expected velocity to be clamped to MAX_SPEED")
        }

        @Test
        fun `applies gravity well force to particle`() = runTest {
            val well = GravityWell(
                id = "well1",
                x = 540f,
                y = 900f,
                strength = 2000f,
                radius = 200f,
                type = GravityWellType.ATTRACT
            )
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 600f,
                    y = 1000f,
                    velocityX = 0f,
                    velocityY = 0f
                ),
                gravityWells = persistentListOf(well),
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            // Particle should be pulled toward the well
            assertTrue(result!!.particle.x < 600f, "Expected particle to move left toward well")
        }
    }

    @Nested
    @DisplayName("Gravity well collection")
    inner class GravityWellCollection {

        @Test
        fun `removes gravity well when collected`() = runTest {
            val well = GravityWell(
                id = "well1",
                x = 540f,
                y = 1000f,
                radius = 50f
            )
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    radius = 10f
                ),
                gravityWells = persistentListOf(well),
                score = 0,
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            assertTrue(result!!.gravityWells.isEmpty(), "Expected gravity well to be removed")
        }

        @Test
        fun `adds score when gravity well is collected`() = runTest {
            val well = GravityWell(
                id = "well1",
                x = 540f,
                y = 1000f,
                radius = 50f
            )
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    radius = 10f
                ),
                gravityWells = persistentListOf(well),
                score = 0,
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 0.1f, 1080f, 2340f)

            assertNotNull(result)
            assertTrue(result!!.score > 0, "Expected score to increase")
        }
    }

    @Nested
    @DisplayName("Score calculation")
    inner class ScoreCalculation {

        @Test
        fun `increases score over time`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f
                ),
                score = 0,
                distance = 0f,
                obstacles = persistentListOf()
            )

            val result = physicsUseCase(initialState, 1f, 1080f, 2340f)

            assertNotNull(result)
            assertTrue(result!!.score > 0, "Expected score to increase over time")
        }

        @Test
        fun `accumulates score across multiple updates`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    velocityY = 100f
                ),
                score = 0,
                distance = 0f,
                obstacles = persistentListOf()
            )

            val result1 = physicsUseCase(initialState, 1f, 1080f, 2340f)!!
            val result2 = physicsUseCase(result1, 1f, 1080f, 2340f)!!

            assertTrue(result2.score > result1.score, "Expected score to accumulate")
        }
    }
}

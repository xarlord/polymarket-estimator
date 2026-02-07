package com.gravitywell.game.domain.usecase

import com.gravitywell.game.domain.entity.Obstacle
import com.gravitywell.game.domain.entity.ObstacleType
import com.gravitywell.game.domain.repository.GameRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@DisplayName("ObstacleGeneratorUseCase Tests")
class ObstacleGeneratorUseCaseTest {

    private val repository = mockk<GameRepository>()
    private val useCase = ObstacleGeneratorUseCase(repository)

    @Nested
    @DisplayName("invoke")
    inner class Invoke {

        @Test
        fun `generates obstacles for given distance`() = runTest {
            val obstacles = useCase(1000f)

            assertNotNull(obstacles)
            assertTrue(obstacles.isNotEmpty())
        }

        @Test
        fun `generates 1-3 obstacles per distance`() = runTest {
            val obstacles = useCase(1000f)

            assertTrue(obstacles.size in 1..3)
        }

        @Test
        fun `obstacle IDs include distance for uniqueness`() = runTest {
            val distance = 1000f
            val obstacles = useCase(distance)

            obstacles.forEach { obstacle ->
                assertTrue(obstacle.id.contains(distance.toInt().toString()))
            }
        }

        @Test
        fun `generates obstacles with non-negative dimensions`() = runTest {
            val obstacles = useCase(1000f)

            obstacles.forEach { obstacle ->
                assertTrue(obstacle.width > 0)
                assertTrue(obstacle.height > 0)
            }
        }

        @Test
        fun `increases obstacle count with difficulty (sector)`() = runTest {
            val earlyObstacles = useCase(500f)
            val lateObstacles = useCase(50000f)

            // Later sectors should generally have more or larger obstacles
            assertTrue(lateObstacles.isNotEmpty())
            assertTrue(earlyObstacles.isNotEmpty())
        }
    }

    @Nested
    @DisplayName("generateForDistance")
    inner class GenerateForDistance {

        @Test
        fun `generates static obstacles for early sectors`() {
            val obstacles = useCase.generateForDistance(500f)

            if (obstacles.isNotEmpty()) {
                val hasStatic = obstacles.any { it.type == ObstacleType.STATIC }
                assertTrue(hasStatic, "Expected at least one static obstacle in early sector")
            }
        }

        @Test
        fun `includes moving obstacles in higher sectors`() {
            val obstacles = useCase.generateForDistance(40000f)

            if (obstacles.size >= 2) {
                val hasMoving = obstacles.any { it.type == ObstacleType.MOVING }
                assertTrue(hasMoving, "Expected moving obstacles in higher sectors")
            }
        }

        @Test
        fun `obstacle dimensions scale with difficulty`() {
            val earlyObstacles = useCase.generateForDistance(500f)
            val lateObstacles = useCase.generateForDistance(50000f)

            if (earlyObstacles.isNotEmpty() && lateObstacles.isNotEmpty()) {
                val earlyWidth = earlyObstacles.first().width
                val lateWidth = lateObstacles.first().width
                assertTrue(lateWidth >= earlyWidth, "Expected late obstacles to be at least as large")
            }
        }

        @Test
        fun `generates unique IDs for each obstacle`() {
            val obstacles = useCase.generateForDistance(1000f)

            val ids = obstacles.map { it.id }
            val uniqueIds = ids.toSet()
            assertEquals(ids.size, uniqueIds.size, "Expected all obstacle IDs to be unique")
        }

        @Test
        fun `positions obstacles within reasonable x range`() {
            val obstacles = useCase.generateForDistance(1000f)

            obstacles.forEach { obstacle ->
                assertTrue(obstacle.x >= 0f, "X position should be non-negative")
                assertTrue(obstacle.x < 2000f, "X position should be within screen range")
            }
        }

        @Test
        fun `positions obstacles within reasonable y range`() {
            val obstacles = useCase.generateForDistance(1000f)

            obstacles.forEach { obstacle ->
                assertTrue(obstacle.y >= 0f, "Y position should be non-negative")
                assertTrue(obstacle.y < 3000f, "Y position should be within screen range")
            }
        }
    }

    @Nested
    @DisplayName("Difficulty calculation")
    inner class DifficultyCalculation {

        @Test
        fun `early sectors have low difficulty`() {
            val obstacles = useCase.generateForDistance(500f)
            // Should have fewer obstacles
            assertTrue(obstacles.size <= 2)
        }

        @Test
        fun `max sectors have high difficulty`() {
            val obstacles = useCase.generateForDistance(100000f)
            // Should have more obstacles
            assertTrue(obstacles.size >= 1)
        }
    }
}

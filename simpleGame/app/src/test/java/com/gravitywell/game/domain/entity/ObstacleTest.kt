package com.gravitywell.game.domain.entity

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("Obstacle Tests")
class ObstacleTest {

    @Nested
    @DisplayName("isColliding")
    inner class IsColliding {

        @Test
        fun `returns true when particle center is inside obstacle`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 100f,
                height = 100f
            )
            val particle = Particle(x = 550f, y = 1050f, radius = 10f)
            assertTrue(obstacle.isColliding(particle))
        }

        @Test
        fun `returns true when particle edge touches obstacle`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 100f,
                height = 100f
            )
            // Particle at left edge (500 - radius = 488, so center at 498 should touch)
            val particle = Particle(x = 488f, y = 1050f, radius = 10f)
            assertTrue(obstacle.isColliding(particle))
        }

        @Test
        fun `returns false when particle is outside obstacle`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 100f,
                height = 100f
            )
            val particle = Particle(x = 400f, y = 1050f, radius = 10f)
            assertFalse(obstacle.isColliding(particle))
        }

        @Test
        fun `returns true for corner collision`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 100f,
                height = 100f
            )
            // Near top-left corner
            val particle = Particle(x = 488f, y = 988f, radius = 10f)
            assertTrue(obstacle.isColliding(particle))
        }

        @Test
        fun `handles zero-width obstacle`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 0f,
                height = 100f
            )
            val particle = Particle(x = 500f, y = 1050f, radius = 10f)
            assertTrue(obstacle.isColliding(particle))
        }

        @Test
        fun `handles zero-height obstacle`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 100f,
                height = 0f
            )
            val particle = Particle(x = 550f, y = 1000f, radius = 10f)
            assertTrue(obstacle.isColliding(particle))
        }

        @Test
        fun `accounts for particle radius correctly`() {
            val obstacle = Obstacle(
                id = "obs1",
                x = 500f,
                y = 1000f,
                width = 100f,
                height = 100f
            )
            // Small particle doesn't reach
            val smallParticle = Particle(x = 485f, y = 1050f, radius = 5f)
            assertFalse(obstacle.isColliding(smallParticle))

            // Large particle does reach
            val largeParticle = Particle(x = 485f, y = 1050f, radius = 20f)
            assertTrue(obstacle.isColliding(largeParticle))
        }
    }
}

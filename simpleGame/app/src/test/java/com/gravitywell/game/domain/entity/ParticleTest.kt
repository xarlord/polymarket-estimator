package com.gravitywell.game.domain.entity

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("Particle Tests")
class ParticleTest {

    @Nested
    @DisplayName("isOutOfBounds")
    inner class IsOutOfBounds {

        @Test
        fun `returns false when particle is inside screen bounds`() {
            val particle = Particle(x = 500f, y = 1000f)
            assertFalse(particle.isOutOfBounds(1080f, 2340f))
        }

        @Test
        fun `returns false when particle is exactly on edge`() {
            val particle = Particle(x = 0f, y = 0f)
            assertFalse(particle.isOutOfBounds(1080f, 2340f))
        }

        @Test
        fun `returns true when particle is beyond left edge`() {
            val particle = Particle(x = -13f, y = 1000f)
            assertTrue(particle.isOutOfBounds(1080f, 2340f))
        }

        @Test
        fun `returns true when particle is beyond right edge`() {
            val particle = Particle(x = 1093f, y = 1000f)
            assertTrue(particle.isOutOfBounds(1080f, 2340f))
        }

        @Test
        fun `returns true when particle is beyond top edge`() {
            val particle = Particle(x = 500f, y = -13f)
            assertTrue(particle.isOutOfBounds(1080f, 2340f))
        }

        @Test
        fun `returns true when particle is beyond bottom edge`() {
            val particle = Particle(x = 500f, y = 2353f)
            assertTrue(particle.isOutOfBounds(1080f, 2340f))
        }

        @Test
        fun `uses default screen dimensions when not specified`() {
            val particle = Particle(x = -13f, y = 1000f)
            assertTrue(particle.isOutOfBounds())
        }

        @Test
        fun `accounts for particle radius in bounds check`() {
            val particle = Particle(x = -12f, y = 1000f, radius = 12f)
            assertFalse(particle.isOutOfBounds(1080f, 2340f))
        }
    }

    @Nested
    @DisplayName("reverseGravity")
    inner class ReverseGravity {

        @Test
        fun `toggles from DOWN to UP`() {
            val particle = Particle(gravityDirection = GravityDirection.DOWN)
            val reversed = particle.reverseGravity()
            assertEquals(GravityDirection.UP, reversed.gravityDirection)
        }

        @Test
        fun `toggles from UP to DOWN`() {
            val particle = Particle(gravityDirection = GravityDirection.UP)
            val reversed = particle.reverseGravity()
            assertEquals(GravityDirection.DOWN, reversed.gravityDirection)
        }

        @Test
        fun `does not modify other properties`() {
            val original = Particle(
                x = 100f,
                y = 200f,
                velocityX = 50f,
                velocityY = 100f,
                skinId = "custom"
            )
            val reversed = original.reverseGravity()
            assertEquals(original.x, reversed.x)
            assertEquals(original.y, reversed.y)
            assertEquals(original.velocityX, reversed.velocityX)
            assertEquals(original.velocityY, reversed.velocityY)
            assertEquals(original.skinId, reversed.skinId)
        }
    }

    @Nested
    @DisplayName("applyGravity")
    inner class ApplyGravity {

        @Test
        fun `increases downward velocity when gravity is DOWN`() {
            val particle = Particle(
                velocityY = 0f,
                gravityDirection = GravityDirection.DOWN
            )
            val updated = particle.applyGravity(0.016f) // ~60fps
            assertTrue(updated.velocityY > 0)
        }

        @Test
        fun `decreases velocity (upward) when gravity is UP`() {
            val particle = Particle(
                velocityY = 0f,
                gravityDirection = GravityDirection.UP
            )
            val updated = particle.applyGravity(0.016f)
            assertTrue(updated.velocityY < 0)
        }

        @Test
        fun `applies gravity proportional to delta time`() {
            val particle = Particle(
                velocityY = 0f,
                gravityDirection = GravityDirection.DOWN
            )
            val updated1 = particle.applyGravity(0.01f)
            val updated2 = particle.applyGravity(0.02f)
            assertTrue(kotlin.math.abs(updated2.velocityY) > kotlin.math.abs(updated1.velocityY))
        }

        @Test
        fun `clamps velocity to MAX_SPEED when going down`() {
            val particle = Particle(
                velocityY = Particle.MAX_SPEED - 100f,
                gravityDirection = GravityDirection.DOWN
            )
            var updated = particle
            repeat(10) {
                updated = updated.applyGravity(0.1f)
            }
            assertTrue(updated.velocityY <= Particle.MAX_SPEED)
        }

        @Test
        fun `clamps velocity to negative MAX_SPEED when going up`() {
            val particle = Particle(
                velocityY = -Particle.MAX_SPEED + 100f,
                gravityDirection = GravityDirection.UP
            )
            var updated = particle
            repeat(10) {
                updated = updated.applyGravity(0.1f)
            }
            assertTrue(updated.velocityY >= -Particle.MAX_SPEED)
        }

        @Test
        fun `does not modify x position`() {
            val particle = Particle(x = 100f, gravityDirection = GravityDirection.DOWN)
            val updated = particle.applyGravity(0.016f)
            assertEquals(100f, updated.x)
        }
    }

    @Nested
    @DisplayName("applyVelocity")
    inner class ApplyVelocity {

        @Test
        fun `updates x position based on velocityX and deltaTime`() {
            val particle = Particle(x = 100f, velocityX = 100f)
            val updated = particle.applyVelocity(0.5f)
            assertEquals(150f, updated.x)
        }

        @Test
        fun `updates y position based on velocityY and deltaTime`() {
            val particle = Particle(y = 100f, velocityY = 200f)
            val updated = particle.applyVelocity(0.5f)
            assertEquals(200f, updated.y)
        }

        @Test
        fun `combines x and y velocity correctly`() {
            val particle = Particle(
                x = 100f,
                y = 100f,
                velocityX = 100f,
                velocityY = 200f
            )
            val updated = particle.applyVelocity(0.5f)
            assertEquals(150f, updated.x)
            assertEquals(200f, updated.y)
        }

        @Test
        fun `handles zero velocity`() {
            val particle = Particle(x = 100f, y = 100f, velocityX = 0f, velocityY = 0f)
            val updated = particle.applyVelocity(0.5f)
            assertEquals(100f, updated.x)
            assertEquals(100f, updated.y)
        }

        @Test
        fun `handles negative velocity`() {
            val particle = Particle(x = 100f, velocityX = -50f)
            val updated = particle.applyVelocity(1f)
            assertEquals(50f, updated.x)
        }

        @Test
        fun `does not modify velocity values`() {
            val particle = Particle(velocityX = 100f, velocityY = 200f)
            val updated = particle.applyVelocity(0.5f)
            assertEquals(100f, updated.velocityX)
            assertEquals(200f, updated.velocityY)
        }
    }
}

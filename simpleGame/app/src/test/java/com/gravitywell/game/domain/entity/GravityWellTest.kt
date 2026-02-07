package com.gravitywell.game.domain.entity

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("GravityWell Tests")
class GravityWellTest {

    @Nested
    @DisplayName("calculateForce")
    inner class CalculateForce {

        @Test
        fun `returns zero force when particle is outside radius`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                radius = 100f
            )
            val (fx, fy) = well.calculateForce(500f, 1200f)
            assertEquals(0f, fx, 0.001f)
            assertEquals(0f, fy, 0.001f)
        }

        @Test
        fun `returns zero force when distance is zero`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                radius = 100f
            )
            val (fx, fy) = well.calculateForce(500f, 1000f)
            assertEquals(0f, fx, 0.001f)
            assertEquals(0f, fy, 0.001f)
        }

        @Test
        fun `returns attractive force toward well center when type is ATTRACT`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                strength = 1000f,
                radius = 100f,
                type = GravityWellType.ATTRACT
            )
            val (fx, fy) = well.calculateForce(450f, 1000f)
            // Force should be positive (pulling right toward 500)
            assertTrue(fx > 0, "Expected positive force (toward well)")
            assertEquals(0f, fy, 0.001f) // No y force when aligned horizontally
        }

        @Test
        fun `returns repulsive force away from well when type is REPEL`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                strength = 1000f,
                radius = 100f,
                type = GravityWellType.REPEL
            )
            val (fx, fy) = well.calculateForce(450f, 1000f)
            // Force should be negative (pushing left away from 500)
            assertTrue(fx < 0, "Expected negative force (away from well)")
        }

        @Test
        fun `force increases with strength`() {
            val weakWell = GravityWell(
                id = "weak",
                x = 500f,
                y = 1000f,
                strength = 500f,
                radius = 100f
            )
            val strongWell = GravityWell(
                id = "strong",
                x = 500f,
                y = 1000f,
                strength = 2000f,
                radius = 100f
            )
            val (weakFx, weakFy) = weakWell.calculateForce(450f, 1000f)
            val (strongFx, strongFy) = strongWell.calculateForce(450f, 1000f)
            assertTrue(kotlin.math.abs(strongFx) > kotlin.math.abs(weakFx))
        }

        @Test
        fun `force decreases with distance squared`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                strength = 1000f,
                radius = 100f
            )
            val (closeFx, _) = well.calculateForce(480f, 1000f)
            val (farFx, _) = well.calculateForce(450f, 1000f)
            assertTrue(kotlin.math.abs(closeFx) > kotlin.math.abs(farFx))
        }

        @Test
        fun `calculates diagonal force correctly`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                strength = 1000f,
                radius = 100f
            )
            val (fx, fy) = well.calculateForce(450f, 950f)
            // Both x and y forces should be positive (pulling toward 500, 1000)
            assertTrue(fx > 0)
            assertTrue(fy > 0)
        }
    }

    @Nested
    @DisplayName("isColliding")
    inner class IsColliding {

        @Test
        fun `returns true when particle is inside gravity well radius`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                radius = 100f
            )
            val particle = Particle(x = 500f, y = 1000f, radius = 10f)
            assertTrue(well.isColliding(particle))
        }

        @Test
        fun `returns true when particle edge touches well edge`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                radius = 100f
            )
            val particle = Particle(x = 500f, y = 890f, radius = 10f)
            assertTrue(well.isColliding(particle))
        }

        @Test
        fun `returns false when particle is outside well radius`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                radius = 100f
            )
            val particle = Particle(x = 500f, y = 850f, radius = 10f)
            assertFalse(well.isColliding(particle))
        }

        @Test
        fun `accounts for particle radius in collision detection`() {
            val well = GravityWell(
                id = "well1",
                x = 500f,
                y = 1000f,
                radius = 100f
            )
            val smallParticle = Particle(x = 500f, y = 890f, radius = 5f)
            val largeParticle = Particle(x = 500f, y = 890f, radius = 15f)
            assertFalse(well.isColliding(smallParticle))
            assertTrue(well.isColliding(largeParticle))
        }
    }
}

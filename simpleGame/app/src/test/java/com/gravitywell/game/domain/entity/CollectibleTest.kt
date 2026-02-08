package com.gravitywell.game.domain.entity

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("Collectible Tests")
class CollectibleTest {

    @Nested
    @DisplayName("isCollected")
    inner class IsCollected {

        @Test
        fun `returns true when particle center is at collectible center`() {
            val collectible = Collectible(
                id = "col1",
                x = 500f,
                y = 1000f,
                radius = 15f
            )
            val particle = Particle(x = 500f, y = 1000f, radius = 10f)
            assertTrue(collectible.isCollected(particle))
        }

        @Test
        fun `returns true when particle overlaps collectible`() {
            val collectible = Collectible(
                id = "col1",
                x = 500f,
                y = 1000f,
                radius = 15f
            )
            val particle = Particle(x = 510f, y = 1000f, radius = 10f)
            assertTrue(collectible.isCollected(particle))
        }

        @Test
        fun `returns false when particle is outside collectible radius`() {
            val collectible = Collectible(
                id = "col1",
                x = 500f,
                y = 1000f,
                radius = 15f
            )
            val particle = Particle(x = 480f, y = 1000f, radius = 10f)
            assertFalse(collectible.isCollected(particle))
        }

        @Test
        fun `returns true when particle edge touches collectible edge`() {
            val collectible = Collectible(
                id = "col1",
                x = 500f,
                y = 1000f,
                radius = 15f
            )
            // Distance between centers = 15 + 10 = 25, so x difference of 25 should touch
            val particle = Particle(x = 525f, y = 1000f, radius = 10f)
            assertTrue(collectible.isCollected(particle))
        }

        @Test
        fun `accounts for both radii in distance calculation`() {
            val collectible = Collectible(
                id = "col1",
                x = 500f,
                y = 1000f,
                radius = 20f
            )
            // Small particle: distance 30 > 20 + 10 = 30, touching at exactly 30
            val smallParticle = Particle(x = 531f, y = 1000f, radius = 10f)
            assertFalse(collectible.isCollected(smallParticle))

            // Large particle: distance 30 < 30 + 20 = 50, overlapping
            val largeParticle = Particle(x = 531f, y = 1000f, radius = 20f)
            assertTrue(collectible.isCollected(largeParticle))
        }

        @Test
        fun `handles diagonal distance correctly`() {
            val collectible = Collectible(
                id = "col1",
                x = 500f,
                y = 1000f,
                radius = 15f
            )
            val particle = Particle(x = 510f, y = 1010f, radius = 10f)
            // Distance = sqrt(10^2 + 10^2) ≈ 14.14, which is < 15 + 10 = 25
            assertTrue(collectible.isCollected(particle))
        }
    }

    @Nested
    @DisplayName("Default values")
    inner class DefaultValues {

        @Test
        fun `uses default radius when not specified`() {
            val collectible = Collectible(id = "col1", x = 500f, y = 1000f)
            assertEquals(Collectible.DEFAULT_RADIUS, collectible.radius)
        }

        @Test
        fun `uses default points when not specified`() {
            val collectible = Collectible(id = "col1", x = 500f, y = 1000f)
            assertEquals(Collectible.DEFAULT_POINTS, collectible.points)
        }
    }
}

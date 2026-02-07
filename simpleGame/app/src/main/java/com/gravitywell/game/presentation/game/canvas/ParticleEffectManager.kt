package com.gravitywell.game.presentation.game.canvas

import androidx.compose.ui.graphics.Color
import com.gravitywell.game.domain.entity.*
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Manages particle effects for game visual feedback ("juice").
 */
class ParticleEffectManager {
    private val particles = mutableListOf<VisualParticle>()
    private val trailPoints = mutableListOf<TrailPoint>()

    private val gravityWellPulses = mutableMapOf<String, Long>()

    /**
     * Updates particle simulation.
     * Returns list of active particles.
     */
    fun update(deltaTime: Float): List<VisualParticle> {
        // Update existing particles
        particles.removeAll { particle ->
            particle.lifetime <= 0f
        }

        particles.forEach { particle ->
            particle.lifetime -= deltaTime * PARTICLE_DECAY_RATE

            // Apply gravity to some particles
            if (particle.type == ParticleType.CONFETTI) {
                particle.velocityY += GRAVITY * deltaTime
            }

            // Update position
            particle.x += particle.velocityX * deltaTime
            particle.y += particle.velocityY * deltaTime
        }

        // Update trail points (remove old ones)
        val now = System.currentTimeMillis()
        trailPoints.removeAll {
            now - it.timestamp > TRAIL_LIFETIME
        }

        return particles.toList()
    }

    /**
     * Adds collectible spark effect.
     */
    fun addCollectibleSpark(x: Float, y: Float) {
        val sparkCount = SPARK_COUNT
        repeat(sparkCount) { i ->
            val angle = (i * 360f / sparkCount) * kotlin.math.PI / 180
            val speed = SPARK_SPEED_MIN + Random.nextFloat() * (SPARK_SPEED_MAX - SPARK_SPEED_MIN)

            particles.add(
                VisualParticle(
                    x = x,
                    y = y,
                    velocityX = cos(angle).toFloat() * speed,
                    velocityY = sin(angle).toFloat() * speed,
                    color = Color(0xFFFFE66D),
                    size = SPARK_SIZE,
                    lifetime = 1f,
                    type = ParticleType.COLLECTIBLE_SPARK
                )
            )
        }
    }

    /**
     * Adds gravity well pulse effect.
     */
    fun addGravityWellPulse(well: GravityWell) {
        val now = System.currentTimeMillis()
        val lastPulse = gravityWellPulses[well.id]

        if (lastPulse == null || now - lastPulse > PULSE_COOLDOWN) {
            gravityWellPulses[well.id] = now

            particles.add(
                VisualParticle(
                    x = well.x,
                    y = well.y,
                    velocityX = 0f,
                    velocityY = 0f,
                    color = when (well.type) {
                        GravityWellType.ATTRACT -> Color(0xFF4ECDC4)
                        GravityWellType.REPEL -> Color(0xFFFF6B6B)
                    },
                    size = well.radius,
                    lifetime = 1f,
                    type = ParticleType.GRAVITY_WELL_PULSE
                )
            )
        }
    }

    /**
     * Adds obstacle hit effect.
     */
    fun addObstacleHit(x: Float, y: Float, width: Float, height: Float) {
        val particleCount = HIT_PARTICLE_COUNT
        repeat(particleCount) {
            particles.add(
                VisualParticle(
                    x = x + Random.nextFloat() * width,
                    y = y + Random.nextFloat() * height,
                    velocityX = (Random.nextFloat() - 0.5f) * HIT_SPEED,
                    velocityY = (Random.nextFloat() - 0.5f) * HIT_SPEED,
                    color = Color(0xFFE76F51),
                    size = HIT_SIZE,
                    lifetime = 1f,
                    type = ParticleType.OBSTACLE_HIT
                )
            )
        }
    }

    /**
     * Adds score popup effect.
     */
    fun addScorePopup(x: Float, y: Float, score: Int) {
        particles.add(
            VisualParticle(
                x = x,
                y = y,
                velocityX = 0f,
                velocityY = -POPUP_SPEED,
                color = Color.White,
                size = POPUP_SIZE,
                lifetime = 1f,
                type = ParticleType.SCORE_POPUP
            )
        )
    }

    /**
     * Adds confetti celebration effect.
     */
    fun addConfetti(centerX: Float, centerY: Float) {
        val confettiCount = CONFETTI_COUNT
        repeat(confettiCount) { i ->
            val angle = (i * 360f / confettiCount) * kotlin.math.PI / 180
            val speed = CONFETTI_SPEED_MIN + Random.nextFloat() * (CONFETTI_SPEED_MAX - CONFETTI_SPEED_MIN)

            particles.add(
                VisualParticle(
                    x = centerX,
                    y = centerY,
                    velocityX = cos(angle).toFloat() * speed,
                    velocityY = sin(angle).toFloat() * speed - CONFETTI_UPWARD_BOOST,
                    color = CONFETTI_COLORS.random(),
                    size = CONFETTI_SIZE,
                    lifetime = 1f,
                    type = ParticleType.CONFETTI
                )
            )
        }
    }

    /**
     * Adds trail point for particle movement.
     */
    fun addTrailPoint(x: Float, y: Float) {
        val now = System.currentTimeMillis()
        trailPoints.add(
            TrailPoint(x = x, y = y, timestamp = now)
        )

        // Limit trail points
        if (trailPoints.size > MAX_TRAIL_POINTS) {
            trailPoints.removeAt(0)
        }
    }

    /**
     * Gets current trail with calculated alpha values.
     */
    fun getTrail(): List<TrailPoint> {
        val now = System.currentTimeMillis()
        return trailPoints.mapIndexed { index, point ->
            val age = now - point.timestamp
            val alpha = 1f - (age.toFloat() / TRAIL_LIFETIME)
            point.copy(alpha = alpha.coerceAtLeast(0f))
        }
    }

    /**
     * Clears all particles and trail.
     */
    fun clear() {
        particles.clear()
        trailPoints.clear()
        gravityWellPulses.clear()
    }

    /**
     * Gets particle count.
     */
    fun getParticleCount(): Int = particles.size

    companion object {
        // Particle settings
        const val PARTICLE_DECAY_RATE = 1.5f
        const val GRAVITY = 500f

        // Trail settings
        const val TRAIL_LIFETIME = 500L // milliseconds
        const val MAX_TRAIL_POINTS = 20

        // Spark effect settings
        const val SPARK_COUNT = 8
        const val SPARK_SPEED_MIN = 100f
        const val SPARK_SPEED_MAX = 200f
        const val SPARK_SIZE = 4f

        // Pulse settings
        const val PULSE_COOLDOWN = 500L

        // Hit effect settings
        const val HIT_PARTICLE_COUNT = 15
        const val HIT_SPEED = 300f
        const val HIT_SIZE = 6f

        // Popup settings
        const val POPUP_SPEED = 100f
        const val POPUP_SIZE = 8f

        // Confetti settings
        const val CONFETTI_COUNT = 50
        const val CONFETTI_SPEED_MIN = 200f
        const val CONFETTI_SPEED_MAX = 400f
        const val CONFETTI_UPWARD_BOOST = 200f
        const val CONFETTI_SIZE = 6f

        val CONFETTI_COLORS = listOf(
            Color(0xFFFF6B6B), // Coral Red
            Color(0xFF4ECDC4), // Teal
            Color(0xFFFFE66D), // Yellow
            Color(0xFF95E1D3), // Mint
            Color(0xFF8338EC), // Purple
            Color(0xFFFFBE0B)  // Amber
        )
    }
}

package com.gravitywell.game.domain.entity

import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

/**
 * Core game state entity.
 * Immutable - all state changes return new instances.
 */
data class GameState(
    val status: GameStatus = GameStatus.READY,
    val particle: Particle = Particle(),
    val gravityWells: PersistentList<GravityWell> = persistentListOf(),
    val obstacles: PersistentList<Obstacle> = persistentListOf(),
    val score: Int = 0,
    val distance: Float = 0f,
    val sector: Int = 1,
    val streak: Int = 0,
    val particlesCollected: Int = 0,
    val gameTimeMillis: Long = 0L
) {
    val isPlaying: Boolean
        get() = status == GameStatus.PLAYING

    val isPaused: Boolean
        get() = status == GameStatus.PAUSED

    val isGameOver: Boolean
        get() = status == GameStatus.GAME_OVER

    val isReady: Boolean
        get() = status == GameStatus.READY

    /**
     * Returns true if game should end based on current state.
     */
    fun shouldEndGame(): Boolean = isPlaying && particle.isOutOfBounds()

    /**
     * Calculates current combo multiplier based on streak.
     */
    fun getComboMultiplier(): Float = when {
        streak >= 10 -> 2.0f
        streak >= 5 -> 1.5f
        streak >= 3 -> 1.2f
        else -> 1.0f
    }
}

/**
 * Player-controlled particle.
 */
data class Particle(
    val x: Float = 0f,
    val y: Float = 0f,
    val velocityX: Float = 0f,
    val velocityY: Float = 0f,
    val radius: Float = PARTICLE_RADIUS,
    val gravityDirection: GravityDirection = GravityDirection.DOWN,
    val skinId: String = "default"
) {
    companion object {
        const val PARTICLE_RADIUS = 12f
        const val MAX_SPEED = 800f
        const val GRAVITY_STRENGTH = 2000f
        const val BOOST_POWER = 1.5f
        const val DEFAULT_SCREEN_WIDTH = 1080f
        const val DEFAULT_SCREEN_HEIGHT = 2340f
        const val PARTICLE_GRAVITY_DOWN = 2000f
        const val PARTICLE_GRAVITY_UP = -2000f
    }

    fun isOutOfBounds(
        screenWidth: Float = DEFAULT_SCREEN_WIDTH,
        screenHeight: Float = DEFAULT_SCREEN_HEIGHT
    ): Boolean {
        return x < -radius || x > screenWidth + radius ||
               y < -radius || y > screenHeight + radius
    }

    fun reverseGravity(): Particle = copy(
        gravityDirection = when (gravityDirection) {
            GravityDirection.DOWN -> GravityDirection.UP
            GravityDirection.UP -> GravityDirection.DOWN
        }
    )

    fun applyGravity(deltaTime: Float): Particle {
        val gravity = when (gravityDirection) {
            GravityDirection.DOWN -> PARTICLE_GRAVITY_DOWN
            GravityDirection.UP -> PARTICLE_GRAVITY_UP
        }
        return copy(
            velocityY = (velocityY + gravity * deltaTime).coerceIn(-MAX_SPEED, MAX_SPEED)
        )
    }

    fun applyVelocity(deltaTime: Float): Particle = copy(
        x = x + velocityX * deltaTime,
        y = y + velocityY * deltaTime
    )
}

/**
 * Direction of gravity affecting the particle.
 */
enum class GravityDirection {
    UP, DOWN
}

/**
 * Status of the game.
 */
enum class GameStatus {
    READY,
    PLAYING,
    PAUSED,
    GAME_OVER
}

/**
 * Gravity well that affects particle trajectory.
 */
data class GravityWell(
    val id: String,
    val x: Float,
    val y: Float,
    val strength: Float = DEFAULT_STRENGTH,
    val radius: Float = DEFAULT_RADIUS,
    val type: GravityWellType = GravityWellType.ATTRACT
) {
    companion object {
        const val DEFAULT_STRENGTH = 1500f
        const val DEFAULT_RADIUS = 150f
    }

    /**
     * Calculates gravitational force on particle at given position.
     */
    fun calculateForce(particleX: Float, particleY: Float): Pair<Float, Float> {
        val dx = x - particleX
        val dy = y - particleY
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)

        if (distance > radius || distance < 1f) return 0f to 0f

        val force = strength / (distance * distance)
        val angle = kotlin.math.atan2(dy, dx)

        val fx = when (type) {
            GravityWellType.ATTRACT -> force * kotlin.math.cos(angle)
            GravityWellType.REPEL -> -force * kotlin.math.cos(angle)
        }
        val fy = when (type) {
            GravityWellType.ATTRACT -> force * kotlin.math.sin(angle)
            GravityWellType.REPEL -> -force * kotlin.math.sin(angle)
        }

        return fx to fy
    }

    fun isColliding(particle: Particle): Boolean {
        val dx = x - particle.x
        val dy = y - particle.y
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
        return distance < (radius + particle.radius)
    }
}

/**
 * Type of gravity well.
 */
enum class GravityWellType {
    ATTRACT,
    REPEL
}

/**
 * Obstacle that ends game on collision.
 */
data class Obstacle(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: ObstacleType = ObstacleType.STATIC
) {
    /**
     * Checks if particle is colliding with this obstacle.
     */
    fun isColliding(particle: Particle): Boolean {
        val closestX = particle.x.coerceIn(x, x + width)
        val closestY = particle.y.coerceIn(y, y + height)
        val dx = particle.x - closestX
        val dy = particle.y - closestY
        return (dx * dx + dy * dy) < (particle.radius * particle.radius)
    }
}

/**
 * Type of obstacle.
 */
enum class ObstacleType {
    STATIC,
    MOVING,
    ROTATING
}

/**
 * Daily gravity pattern for procedural generation.
 * Provides seeded random generation for consistent daily challenges.
 */
data class GravityPattern(
    val seed: Long,
    val date: String,
    val sector: Int,
    val pattern: List<PatternElement> = emptyList()
)

/**
 * Pattern element describing a game object placement.
 */
data class PatternElement(
    val type: PatternElementType,
    val x: Float,
    val y: Float,
    val value: Float = 0f
)

enum class PatternElementType {
    GRAVITY_WELL,
    OBSTACLE,
    COLLECTIBLE
}

/**
 * Player statistics data class.
 */
data class PlayerStats(
    val totalGamesPlayed: Int = 0,
    val totalDistance: Float = 0f,
    val totalCollectibles: Int = 0,
    val perfectOrbits: Int = 0,
    val longestStreak: Int = 0,
    val averageScore: Float = 0f,
    val lastPlayedDate: String = ""
)

/**
 * Collectible item for bonus points.
 */
data class Collectible(
    val id: String,
    val x: Float,
    val y: Float,
    val radius: Float = DEFAULT_RADIUS,
    val points: Int = DEFAULT_POINTS
) {
    companion object {
        const val DEFAULT_RADIUS = 15f
        const val DEFAULT_POINTS = 10
    }

    fun isCollected(particle: Particle): Boolean {
        val dx = x - particle.x
        val dy = y - particle.y
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
        return distance < (radius + particle.radius)
    }
}

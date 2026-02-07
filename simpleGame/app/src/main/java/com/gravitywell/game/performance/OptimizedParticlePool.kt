package com.gravitywell.game.presentation.game.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.gravitywell.game.domain.entity.*

/**
 * Performance-optimized particle system using object pooling.
 * Reduces garbage collection pressure during 60fps gameplay.
 */
class OptimizedParticlePool {

    private val pool = ArrayDeque<VisualParticle>(MAX_POOL_SIZE)
    private var activeParticles = mutableListOf<VisualParticle>()

    /**
     * Acquires a particle from the pool or creates new one.
     */
    fun acquire(
        x: Float,
        y: Float,
        velocityX: Float,
        velocityY: Float,
        color: Color,
        size: Float,
        lifetime: Float,
        type: ParticleType
    ): VisualParticle {
        return if (pool.isNotEmpty()) {
            pool.removeFirst().apply {
                this.x = x
                this.y = y
                this.velocityX = velocityX
                this.velocityY = velocityY
                this.color = color
                this.size = size
                this.lifetime = lifetime
                this.type = type
            }
        } else {
            VisualParticle(
                x = x,
                y = y,
                velocityX = velocityX,
                velocityY = velocityY,
                color = color,
                size = size,
                lifetime = lifetime,
                type = type
            )
        }.also { activeParticles.add(it) }
    }

    /**
     * Releases a particle back to the pool for reuse.
     */
    fun release(particle: VisualParticle) {
        activeParticles.remove(particle)
        if (pool.size < MAX_POOL_SIZE) {
            pool.add(particle)
        }
    }

    /**
     * Gets all active particles.
     */
    fun getActiveParticles(): List<VisualParticle> = activeParticles

    /**
     * Clears all particles (for game reset).
     */
    fun clear() {
        activeParticles.clear()
        pool.clear()
    }

    /**
     * Gets pool statistics for debugging.
     */
    fun getStats(): PoolStats {
        return PoolStats(
            poolSize = pool.size,
            activeCount = activeParticles.size,
            maxSize = MAX_POOL_SIZE
        )
    }

    companion object {
        private const val MAX_POOL_SIZE = 200
    }
}

/**
 * Statistics about the particle pool.
 */
data class PoolStats(
    val poolSize: Int,
    val activeCount: Int,
    val maxSize: Int
)

/**
 * Inline class for trail points to reduce allocations.
 */
@JvmInline
value class TrailPoint(
    val x: Float,
    val val y: Float,
    val alpha: Float,
    val timestamp: Long
)

/**
 * Inline class for visual particles to reduce allocations.
 */
@JvmInline
value class VisualParticle(
    var x: Float,
    var y: Float,
    var velocityX: Float,
    var velocityY: Float,
    val color: Color,
    val size: Float,
    var lifetime: Float,
    val type: ParticleType
)

/**
 * Immutable game state snapshot for thread safety.
 */
@JvmInline
value class GameSnapshot(
    val score: Int,
    val distance: Float,
    val sector: Int,
    val streak: Int,
    val particleX: Float,
    val particleY: Float,
    val gravityDirection: GravityDirection,
    val isPaused: Boolean,
    val isGameOver: Boolean
) {
    companion object {
        /**
         * Creates snapshot from domain game state.
         */
        fun from(state: GameState): GameSnapshot {
            return GameSnapshot(
                score = state.score,
                distance = state.distance,
                sector = state.sector,
                streak = state.streak,
                particleX = state.particle.x,
                particleY = state.particle.y,
                gravityDirection = state.particle.gravityDirection,
                isPaused = state.isPaused,
                isGameOver = state.isGameOver
            )
        }
    }

    /**
     * Converts snapshot back to game state.
     */
    fun toGameState(): GameState {
        return GameState(
            status = when {
                isGameOver -> GameStatus.GAME_OVER
                isPaused -> GameStatus.PAUSED
                else -> GameStatus.PLAYING
            },
            score = score,
            distance = distance,
            sector = sector,
            streak = streak,
            particle = Particle(
                x = particleX,
                y = particleY,
                gravityDirection = gravityDirection
            )
        )
    }
}

/**
 * Performance monitoring utilities.
 */
object PerformanceMonitor {

    private var frameTime = 0L
    private var frameCount = 0
    private var totalFrameTime = 0L

    /**
     * Starts frame timing.
     */
    fun startFrame() {
        frameTime = System.nanoTime()
    }

    /**
     * Ends frame timing and records metrics.
     */
    fun endFrame(): Long {
        val elapsed = System.nanoTime() - frameTime
        totalFrameTime += elapsed
        frameCount++
        return elapsed
    }

    /**
     * Gets average frame time in milliseconds.
     */
    fun getAverageFrameTimeMs(): Double {
        return if (frameCount > 0) {
            (totalFrameTime / frameCount) / 1_000_000.0
        } else {
            0.0
        }
    }

    /**
     * Gets current FPS based on recent frame times.
     */
    fun getCurrentFps(): Int {
        val avgTimeNs = if (frameCount > 0) totalFrameTime / frameCount else 0
        return if (avgTimeNs > 0) {
            (1_000_000_000.0 / avgTimeNs).toInt()
        } else {
            60
        }
    }

    /**
     * Checks if performance is acceptable (>= 55fps).
     */
    fun isPerformanceAcceptable(): Boolean {
        return getCurrentFps() >= 55
    }

    /**
     * Resets performance metrics.
     */
    fun reset() {
        frameCount = 0
        totalFrameTime = 0L
    }

    /**
     * Gets performance statistics.
     */
    fun getStats(): PerfStats {
        return PerfStats(
            averageFrameTimeMs = getAverageFrameTimeMs(),
            currentFps = getCurrentFps(),
            frameCount = frameCount,
            isPerformanceAcceptable = isPerformanceAcceptable()
        )
    }
}

/**
 * Performance statistics.
 */
data class PerfStats(
    val averageFrameTimeMs: Double,
    val currentFps: Int,
    val frameCount: Long,
    val isPerformanceAcceptable: Boolean
)

/**
 * Optimized draw functions that reduce allocations.
 */
object OptimizedDraw {

    // Reusable path objects to avoid allocation
    private val circlePath = android.graphics.Path()
    private val roundRectPath = android.graphics.Path()

    /**
     * Draws circle without allocating new Path objects.
     */
    fun drawCircleOptimized(
        canvas: android.graphics.Canvas,
        x: Float,
        y: Float,
        radius: Float,
        paint: android.graphics.Paint
    ) {
        canvas.drawCircle(x, y, radius, paint)
    }

    /**
     * Draws round rect without allocating new Path objects.
     */
    fun drawRoundRectOptimized(
        canvas: android.graphics.Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
        paint: android.graphics.Paint
    ) {
        // Use canvas native round rect (more efficient than path)
        canvas.drawRoundRect(
            android.graphics.RectF(x, y, x + width, y + height),
            cornerRadius,
            cornerRadius,
            paint
        )
    }
}

/**
 * Pre-calculated graphics data for performance.
 */
object PrecomputedGraphics {

    // Pre-computed star points for collectibles
    private val starPoints = Array(5) { angle ->
        val outerRadius = 1f
        val innerRadius = 0.5f
        Pair(
            kotlin.math.cos(kotlin.math.toRadians(angle * 72.0)).toFloat() * outerRadius to
                    kotlin.math.sin(kotlin.math.toRadians(angle * 72.0)).toFloat() * outerRadius,
            kotlin.math.cos(kotlin.math.toRadians((angle + 0.5) * 72.0)).toFloat() * innerRadius to
                    kotlin.math.sin(kotlin.math.toRadians((angle + 0.5) * 72.0)).toFloat() * innerRadius
        )
    }

    /**
     * Gets pre-computed star points for drawing.
     */
    fun getStarPoints(centerX: Float, centerY: Float, radius: Float): List<Pair<Offset, Offset>> {
        return starPoints.map { (outer, inner) ->
            Pair(
                Offset(centerX + outer.first * radius, centerY + outer.second * radius),
                Offset(centerX + inner.first * radius, centerY + inner.second * radius)
            )
        }
    }

    // Pre-computed gravity field lines
    private val gravityFieldLines = (0 until 8).map { angle ->
        val rad = kotlin.math.toRadians(angle * 45.0)
        Pair(
            kotlin.math.cos(rad).toFloat() * 0.3f to kotlin.math.sin(rad).toFloat() * 0.3f,
            kotlin.math.cos(rad).toFloat() * 0.8f to kotlin.math.sin(rad).toFloat() * 0.8f
        )
    }

    /**
     * Gets pre-computed gravity field line coordinates.
     */
    fun getGravityFieldLines(
        centerX: Float,
        centerY: Float,
        radius: Float
    ): List<Pair<Offset, Offset>> {
        return gravityFieldLines.map { (inner, outer) ->
            Pair(
                Offset(centerX + inner.first * radius, centerY + inner.second * radius),
                Offset(centerX + outer.first * radius, centerY + outer.second * radius)
            )
        }
    }
}

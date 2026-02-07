package com.gravitywell.game.performance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.gravitywell.game.domain.entity.*
import kotlinx.collections.immutable.PersistentList
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Performance profiling utilities for the game loop.
 * Monitors frame times, allocations, and performance bottlenecks.
 */
class GameProfiler {

    private val frameTimes = ArrayDeque<Long>(MAX_FRAME_SAMPLES)
    private val allocationTracker = AllocationTracker()
    private var lastFrameTime = 0L

    /**
     * Starts profiling a frame.
     */
    fun startFrame() {
        lastFrameTime = System.nanoTime()
        allocationTracker.resetFrame()
    }

    /**
     * Ends profiling a frame and records metrics.
     */
    fun endFrame(): FrameMetrics {
        val frameTime = System.nanoTime() - lastFrameTime

        // Add to frame time history
        frameTimes.addLast(frameTime)
        if (frameTimes.size > MAX_FRAME_SAMPLES) {
            frameTimes.removeFirst()
        }

        return FrameMetrics(
            frameTimeMs = frameTime / 1_000_000.0,
            fps = calculateFps(frameTime),
            allocations = allocationTracker.getAllocationsThisFrame()
        )
    }

    /**
     * Calculates FPS from frame time in nanoseconds.
     */
    private fun calculateFps(frameTimeNs: Long): Int {
        return if (frameTimeNs > 0) {
            (1_000_000_000.0 / frameTimeNs).toInt()
        } else {
            60
        }
    }

    /**
     * Gets average FPS over recent frames.
     */
    fun getAverageFps(): Double {
        if (frameTimes.isEmpty()) return 60.0

        val avgTimeNs = frameTimes.average()
        return if (avgTimeNs > 0) {
            1_000_000_000.0 / avgTimeNs
        } else {
            60.0
        }
    }

    /**
     * Gets frame time percentiles.
     */
    fun getFrameTimePercentiles(): FrameTimePercentiles {
        if (frameTimes.isEmpty()) {
            return FrameTimePercentiles(0.0, 0.0, 0.0, 0.0)
        }

        val sorted = frameTimes.sorted()
        val count = sorted.size

        return FrameTimePercentiles(
            p50 = sorted[count / 2] / 1_000_000.0,
            p95 = sorted[(count * 95) / 100] / 1_000_000.0,
            p99 = sorted[(count * 99) / 100] / 1_000_000.0,
            max = sorted.last() / 1_000_000.0
        )
    }

    /**
     * Checks if game is running at target FPS.
     */
    fun isRunningAtTargetFps(): Boolean {
        return getAverageFps() >= TARGET_FPS - FPS_TOLERANCE
    }

    /**
     * Gets performance report with recommendations.
     */
    fun getPerformanceReport(): PerformanceReport {
        val avgFps = getAverageFps()
        val percentiles = getFrameTimePercentiles()
        val allocations = allocationTracker.getTotalAllocations()

        val issues = mutableListOf<String>()
        val recommendations = mutableListOf<String>()

        // Check for performance issues
        if (avgFps < TARGET_FPS - FPS_TOLERANCE) {
            issues.add("Average FPS below target (${avgFps.toInt()} < $TARGET_FPS)")
            recommendations.add("Optimize particle count or reduce visual effects")
        }

        if (percentiles.p99 > 20.0) { // 99th percentile over 20ms
            issues.add("Severe frame drops detected (p99: ${"%.2f".format(percentiles.p99)}ms)")
            recommendations.add("Investigate frame spikes, possibly due to GC or heavy computations")
        }

        if (allocations > MAX_ALLOCATIONS_PER_FRAME) {
            issues.add("High allocation count (${allocations} per frame)")
            recommendations.add("Increase object pooling, reduce allocations in game loop")
        }

        return PerformanceReport(
            averageFps = avgFps,
            frameTimePercentiles = percentiles,
            totalAllocations = allocations,
            issues = issues.toList(),
            recommendations = recommendations.toList()
        )
    }

    /**
     * Profiles a specific game state for bottlenecks.
     */
    fun profileGameState(state: GameState): GameStateProfile {
        val complexity = calculateStateComplexity(state)
        val estimatedLoadTime = estimateLoadTimeMs(complexity)

        return GameStateProfile(
            score = state.score,
            distance = state.distance,
            sector = state.sector,
            gravityWellCount = state.gravityWells.size,
            obstacleCount = state.obstacles.size,
            complexityScore = complexity,
            estimatedLoadTime = estimatedLoadTime,
            recommendedOptimizations = getOptimizations(state, complexity)
        )
    }

    private fun calculateStateComplexity(state: GameState): Int {
        var complexity = 0

        // Base complexity
        complexity += 10

        // Gravity wells add complexity
        complexity += state.gravityWells.size * 5

        // Obstacles add complexity
        complexity += state.obstacles.size * 3

        // Moving obstacles add more
        state.obstacles.forEach { obstacle ->
            if (obstacle.type == ObstacleType.MOVING) complexity += 5
            if (obstacle.type == ObstacleType.ROTATING) complexity += 7
        }

        // Particle trail adds complexity
        complexity += 5

        return complexity
    }

    private fun estimateLoadTimeMs(complexity: Int): Double {
        // Base load time plus complexity factor
        return BASE_LOAD_TIME_MS + (complexity * 0.1)
    }

    private fun getOptimizations(state: GameState, complexity: Int): List<String> {
        val optimizations = mutableListOf<String>()

        if (state.gravityWells.size > 10) {
            optimizations.add("Consider limiting gravity wells to 8-10 for better performance")
        }

        if (state.obstacles.size > 15) {
            optimizations.add("Consider culling off-screen obstacles")
        }

        if (complexity > 100) {
            optimizations.add("Reduce particle effects in complex scenes")
        }

        // TODO: Add particleTrail to GameState for trail profiling
        // if (state.particleTrail.size > 20) {
        //     optimizations.add("Limit trail length to 15-20 points")
        // }

        return optimizations
    }

    companion object {
        const val MAX_FRAME_SAMPLES = 300 // 5 seconds at 60fps
        const val TARGET_FPS = 60
        const val FPS_TOLERANCE = 5
        const val BASE_LOAD_TIME_MS = 2.0
        const val MAX_ALLOCATIONS_PER_FRAME = 50
    }
}

/**
 * Frame metrics from profiler.
 */
data class FrameMetrics(
    val frameTimeMs: Double,
    val fps: Int,
    val allocations: Int
)

/**
 * Frame time percentiles for performance analysis.
 */
data class FrameTimePercentiles(
    val p50: Double, // Median
    val p95: Double,
    val p99: Double,
    val max: Double
)

/**
 * Performance report with recommendations.
 */
data class PerformanceReport(
    val averageFps: Double,
    val frameTimePercentiles: FrameTimePercentiles,
    val totalAllocations: Long,
    val issues: List<String>,
    val recommendations: List<String>
)

/**
 * Game state profile for bottleneck analysis.
 */
data class GameStateProfile(
    val score: Int,
    val distance: Float,
    val sector: Int,
    val gravityWellCount: Int,
    val obstacleCount: Int,
    val complexityScore: Int,
    val estimatedLoadTime: Double,
    val recommendedOptimizations: List<String>
)

/**
 * Allocation tracker for monitoring memory allocations.
 */
class AllocationTracker {

    private var allocationsThisFrame = 0
    private var totalAllocations = 0L
    private val allocationsByType = mutableMapOf<String, Int>()

    /**
     * Records an object allocation.
     */
    fun recordAllocation(type: String) {
        allocationsThisFrame++
        totalAllocations++
        allocationsByType[type] = (allocationsByType[type] ?: 0) + 1
    }

    /**
     * Resets frame allocation counter.
     */
    fun resetFrame() {
        allocationsThisFrame = 0
    }

    /**
     * Gets allocations this frame.
     */
    fun getAllocationsThisFrame(): Int = allocationsThisFrame

    /**
     * Gets total allocations since start.
     */
    fun getTotalAllocations(): Long = totalAllocations

    /**
     * Gets breakdown by type.
     */
    fun getAllocationsByType(): Map<String, Int> = allocationsByType

    /**
     * Gets allocation statistics.
     */
    fun getStats(): AllocationStats {
        return AllocationStats(
            thisFrame = allocationsThisFrame,
            total = totalAllocations,
            byType = allocationsByType.toMap()
        )
    }
}

/**
 * Allocation statistics.
 */
data class AllocationStats(
    val thisFrame: Int,
    val total: Long,
    val byType: Map<String, Int>
)

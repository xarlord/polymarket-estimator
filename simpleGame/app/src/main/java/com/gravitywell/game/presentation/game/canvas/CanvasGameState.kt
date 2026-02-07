package com.gravitywell.game.presentation.game.canvas

import com.gravitywell.game.domain.entity.*

/**
 * UI state for canvas rendering.
 * Contains all visual state needed for drawing.
 */
data class CanvasGameState(
    val particle: Particle = Particle(),
    val gravityWells: List<GravityWell> = emptyList(),
    val obstacles: List<Obstacle> = emptyList(),
    val collectibles: List<Collectible> = emptyList(),
    val particleTrail: List<TrailPoint> = emptyList(),
    val score: Int = 0,
    val distance: Float = 0f,
    val sector: Int = 1,
    val streak: Int = 0,
    val gameTimeMillis: Long = 0L,
    val screenShakeIntensity: Float = 0f,
    val flashAlpha: Float = 0f,
    val particles: List<VisualParticle> = emptyList()
) {
    companion object {
        fun fromDomain(state: com.gravitywell.game.domain.entity.GameState): CanvasGameState {
            return CanvasGameState(
                particle = state.particle,
                gravityWells = state.gravityWells.toList(),
                obstacles = state.obstacles.toList(),
                collectibles = emptyList(), // Would be extracted from state
                particleTrail = emptyList(), // Would be built separately
                score = state.score,
                distance = state.distance,
                sector = state.sector,
                streak = state.streak,
                gameTimeMillis = state.gameTimeMillis,
                screenShakeIntensity = 0f,
                flashAlpha = 0f,
                particles = emptyList()
            )
        }
    }
}

/**
 * Point in the particle trail for visual effect.
 */
data class TrailPoint(
    var x: Float,
    var y: Float,
    var alpha: Float = 1f,
    var timestamp: Long = System.currentTimeMillis()
)

/**
 * Visual particle for effects.
 */
data class VisualParticle(
    var x: Float,
    var y: Float,
    var velocityX: Float,
    var velocityY: Float,
    var color: androidx.compose.ui.graphics.Color,
    var size: Float,
    var lifetime: Float, // 0 to 1
    var type: ParticleType
)

enum class ParticleType {
    COLLECTIBLE_SPARK,
    GRAVITY_WELL_PULSE,
    OBSTACLE_HIT,
    SCORE_POPUP,
    CONFETTI
}

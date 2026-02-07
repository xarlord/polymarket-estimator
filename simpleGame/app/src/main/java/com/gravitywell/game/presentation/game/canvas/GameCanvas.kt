package com.gravitywell.game.presentation.game.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.gravitywell.game.domain.entity.*

// Private constants for the game canvas
private const val MAX_SECTOR = 50
private const val PARTICLE_TRAIL_WIDTH = 8f
private const val PARTICLE_TRAIL_CORNER = 20f

/**
 * Canvas for rendering the Gravity Well game.
 * Renders particle, gravity wells, obstacles, and effects at 60fps.
 */
@Composable
fun GameCanvas(
    state: CanvasGameState,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        onDraw = {
            drawBackground(state)
            drawGravityWells(state)
            drawObstacles(state)
            drawParticleTrail(state)
            drawParticle(state)
            drawCollectibles(state)
            drawEffects(state)
            drawHUD(state)
        }
    )
}

/**
 * Draw scope extension for game rendering.
 */

private fun DrawScope.drawBackground(state: CanvasGameState) {
    // Draw subtle gradient or pattern based on sector
    val sectorAlpha = (state.sector.toFloat() / MAX_SECTOR).coerceIn(0f, 1f)

    // Draw sector indicator at bottom - use hardcoded color instead of MaterialTheme
    drawCircle(
        color = Color(0xFF4ECDC4).copy(alpha = 0.1f),
        radius = size.width * 0.3f,
        center = Offset(size.width / 2, size.height + size.width * 0.2f)
    )
}

private fun DrawScope.drawGravityWells(state: CanvasGameState) {
    state.gravityWells.forEach { well ->
        val offset = Offset(well.x, well.y)
        val radius = well.radius

        // Outer glow
        drawCircle(
            color = when (well.type) {
                GravityWellType.ATTRACT -> Color(0xFF4ECDC4).copy(alpha = 0.3f)
                GravityWellType.REPEL -> Color(0xFFFF6B6B).copy(alpha = 0.3f)
            },
            radius = radius * 1.2f,
            center = offset
        )

        // Main circle
        drawCircle(
            color = when (well.type) {
                GravityWellType.ATTRACT -> Color(0xFF4ECDC4)
                GravityWellType.REPEL -> Color(0xFFFF6B6B)
            },
            radius = radius,
            center = offset
        )

        // Inner pulsing effect
        val pulseRadius = radius * 0.6f + (kotlin.math.sin(state.gameTimeMillis / 200.0) * 10).toFloat()
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = pulseRadius.coerceIn(0f, radius),
            center = offset
        )

        // Gravity field lines (decorative)
        if (well.type == GravityWellType.ATTRACT) {
            drawGravityFieldLines(offset, radius)
        } else {
            drawRepelFieldLines(offset, radius)
        }
    }
}

private fun DrawScope.drawGravityFieldLines(center: Offset, radius: Float) {
    val lineCount = 8
    repeat(lineCount) { i ->
        val angle = (i * 360f / lineCount) * kotlin.math.PI / 180
        val startX = center.x + kotlin.math.cos(angle).toFloat() * radius * 0.3f
        val startY = center.y + kotlin.math.sin(angle).toFloat() * radius * 0.3f
        val endX = center.x + kotlin.math.cos(angle).toFloat() * radius * 0.8f
        val endY = center.y + kotlin.math.sin(angle).toFloat() * radius * 0.8f

        drawLine(
            color = Color.White.copy(alpha = 0.3f),
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawRepelFieldLines(center: Offset, radius: Float) {
    // Draw dashed ring for repel
    drawCircle(
        color = Color.White.copy(alpha = 0.3f),
        radius = radius * 0.7f,
        center = center,
        style = Stroke(
            width = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )
    )
}

private fun DrawScope.drawObstacles(state: CanvasGameState) {
    state.obstacles.forEach { obstacle ->
        val topLeft = Offset(obstacle.x, obstacle.y)

        when (obstacle.type) {
            ObstacleType.STATIC -> {
                // Solid obstacle with warning pattern
                drawRoundRect(
                    color = Color(0xFF2C3E50),
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                )

                // Warning stripes
                drawWarningStripes(obstacle)
            }
            ObstacleType.MOVING -> {
                // Animated obstacle (movement handled in game loop)
                drawRoundRect(
                    color = Color(0xFFE76F51),
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                )

                // Motion indicator
                drawMotionIndicator(obstacle)
            }
            ObstacleType.ROTATING -> {
                // Rotating obstacle indicator
                drawRoundRect(
                    color = Color(0xFF264653),
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                )

                // Rotation arrows
                drawRotationIndicator(obstacle, state.gameTimeMillis)
            }
        }
    }
}

private fun DrawScope.drawWarningStripes(obstacle: Obstacle) {
    val stripeCount = 3
    val stripeWidth = obstacle.width / stripeCount

    repeat(stripeCount) { i ->
        if (i % 2 == 0) {
            drawRect(
                color = Color.Yellow.copy(alpha = 0.5f),
                topLeft = Offset(obstacle.x + i * stripeWidth, obstacle.y),
                size = androidx.compose.ui.geometry.Size(stripeWidth, obstacle.height)
            )
        }
    }
}

private fun DrawScope.drawMotionIndicator(obstacle: Obstacle) {
    // Small arrows indicating movement
    val arrowY = obstacle.y + obstacle.height / 2
    drawLine(
        color = Color.White,
        start = Offset(obstacle.x + 10f, arrowY),
        end = Offset(obstacle.x + obstacle.width - 10f, arrowY),
        strokeWidth = 3f
    )
}

private fun DrawScope.drawRotationIndicator(obstacle: Obstacle, timeMillis: Long) {
    // Rotating corner indicators
    val rotation = (timeMillis / 500f) % 360f
    val corners = listOf(
        Offset(obstacle.x, obstacle.y),
        Offset(obstacle.x + obstacle.width, obstacle.y),
        Offset(obstacle.x, obstacle.y + obstacle.height),
        Offset(obstacle.x + obstacle.width, obstacle.y + obstacle.height)
    )

    corners.forEach { corner ->
        drawCircle(
            color = Color(0xFF95E1D3),
            radius = 6f,
            center = corner
        )
    }
}

private fun DrawScope.drawParticleTrail(state: CanvasGameState) {
    if (state.particleTrail.size < 2) return

    val trailPath = Path().apply {
        moveTo(state.particleTrail.first().x, state.particleTrail.first().y)
        state.particleTrail.drop(1).forEach { point ->
            lineTo(point.x, point.y)
        }
    }

    // Draw trail with fading opacity - use hardcoded color
    drawPath(
        color = Color(0xFF4ECDC4).copy(alpha = 0.4f),
        path = trailPath,
        style = Stroke(
            width = PARTICLE_TRAIL_WIDTH,
            pathEffect = PathEffect.cornerPathEffect(PARTICLE_TRAIL_CORNER)
        )
    )
}

private fun DrawScope.drawParticle(state: CanvasGameState) {
    val particle = state.particle
    val offset = Offset(particle.x, particle.y)

    // Glow effect
    drawCircle(
        color = Color(0xFFA8E6CF).copy(alpha = 0.3f),
        radius = particle.radius * 2,
        center = offset
    )

    // Main particle body
    drawCircle(
        color = Color(0xFFA8E6CF),
        radius = particle.radius,
        center = offset
    )

    // Inner highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.6f),
        radius = particle.radius * 0.4f,
        center = Offset(
            x = particle.x - particle.radius * 0.2f,
            y = particle.y - particle.radius * 0.2f
        )
    )

    // Gravity direction indicator
    drawGravityIndicator(particle, offset)
}

private fun DrawScope.drawGravityIndicator(particle: Particle, offset: Offset) {
    val indicatorSize = particle.radius * 0.4f
    val offsetY = when (particle.gravityDirection) {
        GravityDirection.DOWN -> particle.radius + indicatorSize + 5f
        GravityDirection.UP -> -particle.radius - indicatorSize - 5f
    }

    // Draw arrow
    val arrowPath = Path().apply {
        val centerX = offset.x
        val centerY = offset.y + offsetY
        val arrowSize = indicatorSize

        when (particle.gravityDirection) {
            GravityDirection.DOWN -> {
                moveTo(centerX, centerY - arrowSize)
                lineTo(centerX - arrowSize * 0.6f, centerY)
                lineTo(centerX + arrowSize * 0.6f, centerY)
                close()
            }
            GravityDirection.UP -> {
                moveTo(centerX, centerY + arrowSize)
                lineTo(centerX - arrowSize * 0.6f, centerY)
                lineTo(centerX + arrowSize * 0.6f, centerY)
                close()
            }
        }
    }

    drawPath(
        color = Color.White,
        path = arrowPath
    )
}

private fun DrawScope.drawCollectibles(state: CanvasGameState) {
    state.collectibles.forEach { collectible ->
        val offset = Offset(collectible.x, collectible.y)

        // Glow
        drawCircle(
            color = Color(0xFFFFE66D).copy(alpha = 0.4f),
            radius = collectible.radius * 1.5f,
            center = offset
        )

        // Main body
        drawCircle(
            color = Color(0xFFFFE66D),
            radius = collectible.radius,
            center = offset
        )

        // Star points (decorative)
        drawStarPoints(collectible, offset, state.gameTimeMillis)
    }
}

private fun DrawScope.drawStarPoints(collectible: Collectible, offset: Offset, timeMillis: Long) {
    val points = 5
    val outerRadius = collectible.radius * 0.8f
    val innerRadius = collectible.radius * 0.4f
    val rotation = (timeMillis / 1000f) % 360f

    repeat(points) { i ->
        val angle1 = (rotation + i * 360f / points) * kotlin.math.PI / 180
        val angle2 = (rotation + (i + 0.5f) * 360f / points) * kotlin.math.PI / 180

        val x1 = offset.x + kotlin.math.cos(angle1).toFloat() * outerRadius
        val y1 = offset.y + kotlin.math.sin(angle1).toFloat() * outerRadius
        val x2 = offset.x + kotlin.math.cos(angle2).toFloat() * innerRadius
        val y2 = offset.y + kotlin.math.sin(angle2).toFloat() * innerRadius

        drawLine(
            color = Color.White.copy(alpha = 0.6f),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawEffects(state: CanvasGameState) {
    // Draw screen shake effect
    if (state.screenShakeIntensity > 0f) {
        val shakeX = (kotlin.math.random() - 0.5) * 2 * state.screenShakeIntensity
        val shakeY = (kotlin.math.random() - 0.5) * 2 * state.screenShakeIntensity
        // Canvas shake is handled by transform
    }

    // Draw combo indicator
    if (state.streak >= 3) {
        drawComboIndicator(state)
    }

    // Draw flash effect
    if (state.flashAlpha > 0f) {
        drawRect(
            color = Color.White.copy(alpha = state.flashAlpha),
            size = size
        )
    }
}

private fun DrawScope.drawComboIndicator(state: CanvasGameState) {
    val comboText = "${state.streak}x"
    val comboColor = when {
        state.streak >= 10 -> Color(0xFFFF6B6B)
        state.streak >= 5 -> Color(0xFFFFE66D)
        else -> Color(0xFF4ECDC4)
    }

    // Combo circle at bottom center
    val comboY = size.height - 100f
    drawCircle(
        color = comboColor.copy(alpha = 0.3f),
        radius = 50f + state.streak.toFloat().coerceAtMost(30f),
        center = Offset(size.width / 2, comboY)
    )
}

private fun DrawScope.drawHUD(state: CanvasGameState) {
    // Score at top center
    drawScore(state)

    // Distance at top left
    drawDistance(state)

    // Sector indicator at top right
    drawSector(state)
}

private fun DrawScope.drawScore(state: CanvasGameState) {
    // Score would be drawn as text, but Compose Canvas doesn't support text easily
    // We'll use a Text composable overlay instead
}

private fun DrawScope.drawDistance(state: CanvasGameState) {
    val distanceText = "${state.distance.toInt()}m"
    // Distance indicator
    val barWidth = 200f
    val progress = (state.distance % 1000f) / 1000f

    // Background bar
    drawRoundRect(
        color = Color.White.copy(alpha = 0.2f),
        topLeft = Offset(20f, 80f),
        size = androidx.compose.ui.geometry.Size(barWidth, 8f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
    )

    // Progress bar
    drawRoundRect(
        color = MaterialTheme.colorScheme.primary,
        topLeft = Offset(20f, 80f),
        size = androidx.compose.ui.geometry.Size(barWidth * progress, 8f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawSector(state: CanvasGameState) {
    val sectorText = "S${state.sector}"
    val xPos = size.width - 80f

    // Sector badge background
    drawRoundRect(
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
        topLeft = Offset(xPos - 40f, 40f),
        size = androidx.compose.ui.geometry.Size(80f, 40f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f)
    )
}

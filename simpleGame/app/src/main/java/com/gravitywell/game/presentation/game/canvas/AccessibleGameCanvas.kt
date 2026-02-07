package com.gravitywell.game.presentation.game.canvas

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.LiveRegionMode
import com.gravitywell.game.domain.entity.GravityDirection
import com.gravitywell.game.presentation.theme.LocalAccessibilityMode
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Accessible game canvas with screen reader support and proper semantics.
 */
@Composable
fun AccessibleGameCanvas(
    state: CanvasGameState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    onAccessibilityValueChanged: (String) -> Unit = {}
) {
    val accessibilityMode = LocalAccessibilityMode.current

    // Track current game state for screen reader announcements
    var gameStateDescription by remember { mutableStateOf("") }

    // Update description when state changes
    androidx.compose.runtime.LaunchedEffect(state.score, state.streak, state.isGameOver(state)) {
        gameStateDescription = buildGameDescription(state, accessibilityMode)
        if (gameStateDescription.isNotEmpty()) {
            onAccessibilityValueChanged(gameStateDescription)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                // Main game canvas semantics
                contentDescription = gameStateDescription
                stateDescription = "Game canvas. Tap anywhere to reverse gravity."

                // Live region for dynamic updates
                liveRegion = LiveRegionMode.Polite
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        onTap()
                        // Announce gravity reversal
                        val newDirection = when (state.particle.gravityDirection) {
                            GravityDirection.DOWN -> "up"
                            GravityDirection.UP -> "down"
                        }
                        onAccessibilityValueChanged("Gravity reversed to $newDirection")
                    }
                )
            }
    ) {
        // Use semantic descriptions for canvas elements
        AccessibleCanvasContent(state, accessibilityMode)
    }
}

/**
 * Canvas content with proper semantic labeling.
 */
@Composable
private fun AccessibleCanvasContent(
    state: CanvasGameState,
    accessibilityMode: com.gravitywell.game.presentation.theme.AccessibilityMode
) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        // Draw game with accessibility adjustments
        drawAccessibleGame(state, accessibilityMode)
    }
}

/**
 * Extension to DrawScope for accessible game rendering.
 */
private fun DrawScope.drawAccessibleGame(
    state: CanvasGameState,
    accessibilityMode: com.gravitywell.game.presentation.theme.AccessibilityMode
) {
    // Draw background
    drawRect(
        color = androidx.compose.ui.graphics.Color.Black,
        size = size
    )

    // Draw gravity wells with enhanced visibility
    state.gravityWells.forEach { well ->
        val wellColor = when (well.type) {
            com.gravitywell.game.domain.entity.GravityWellType.ATTRACT ->
                if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
                    androidx.compose.ui.graphics.Color.White
                } else {
                    androidx.compose.ui.graphics.Color(0xFF4ECDC4)
                }
            com.gravitywell.game.domain.entity.GravityWellType.REPEL ->
                if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
                    androidx.compose.ui.graphics.Color.White
                } else {
                    androidx.compose.ui.graphics.Color(0xFFFF6B6B)
                }
        }

        // Draw well with enhanced border for visibility
        drawCircle(
            color = wellColor,
            radius = well.radius * 1.1f,
            center = androidx.compose.ui.geometry.Offset(well.x, well.y)
        )

        // Add high-contrast outline
        if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
            drawCircle(
                color = androidx.compose.ui.graphics.Color.Black,
                radius = well.radius * 1.1f,
                center = androidx.compose.ui.geometry.Offset(well.x, well.y),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
        }
    }

    // Draw obstacles with enhanced visibility
    state.obstacles.forEach { obstacle ->
        val obstacleColor = when (obstacle.type) {
            com.gravitywell.game.domain.entity.ObstacleType.STATIC,
            com.gravitywell.game.domain.entity.ObstacleType.MOVING,
            com.gravitywell.game.domain.entity.ObstacleType.ROTATING ->
                if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
                    androidx.compose.ui.graphics.Color.White
                } else {
                    androidx.compose.ui.graphics.Color(0xFFFF4757)
                }
        }

        drawRect(
            color = obstacleColor,
            topLeft = androidx.compose.ui.geometry.Offset(obstacle.x, obstacle.y),
            size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height)
        )

        // Add high-contrast outline
        if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
            drawRect(
                color = androidx.compose.ui.graphics.Color.Black,
                topLeft = androidx.compose.ui.geometry.Offset(obstacle.x, obstacle.y),
                size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )
        }
    }

    // Draw particle
    drawCircle(
        color = if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
            androidx.compose.ui.graphics.Color.White
        } else {
            androidx.compose.ui.graphics.Color(0xFFA8E6CF)
        },
        radius = state.particle.radius * 1.5f,
        center = androidx.compose.ui.geometry.Offset(state.particle.x, state.particle.y)
    )
}
                    adjustColor(androidx.compose.ui.graphics.Color(0xFF2C3E50))
                }
            }
            com.gravitywell.game.domain.entity.ObstacleType.MOVING -> {
                adjustColor(androidx.compose.ui.graphics.Color(0xFFE76F51))
            }
            com.gravitywell.game.domain.entity.ObstacleType.ROTATING -> {
                adjustColor(androidx.compose.ui.graphics.Color(0xFF264653))
            }
        }

        drawRoundRect(
            color = obstacleColor,
            topLeft = androidx.compose.ui.geometry.Offset(obstacle.x, obstacle.y),
            size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
        )

        // High contrast outline
        if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
            drawRoundRect(
                color = androidx.compose.ui.graphics.Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(obstacle.x, obstacle.y),
                size = androidx.compose.ui.geometry.Size(obstacle.width, obstacle.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )
        }
    }

    // Draw particle with enhanced visibility
    val particleColor = if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
        androidx.compose.ui.graphics.Color.White
    } else {
        adjustColor(MaterialTheme.colorScheme.primary)
    }

    drawCircle(
        color = particleColor,
        radius = state.particle.radius * 1.2f, // Slightly larger
        center = androidx.compose.ui.geometry.Offset(state.particle.x, state.particle.y)
    )

    // High contrast outline for particle
    if (accessibilityMode is com.gravitywell.game.presentation.theme.AccessibilityMode.HighContrast) {
        drawCircle(
            color = androidx.compose.ui.graphics.Color.Black,
            radius = state.particle.radius * 1.2f,
            center = androidx.compose.ui.geometry.Offset(state.particle.x, state.particle.y),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
    }
}

/**
 * Builds a human-readable description of the current game state.
 */
fun buildGameDescription(
    state: CanvasGameState,
    accessibilityMode: com.gravitywell.game.presentation.theme.AccessibilityMode
): String {
    val parts = mutableListOf<String>()

    when {
        state.isGameOver(state) -> {
            parts.add("Game over")
            parts.add("Score: ${state.score}")
        }
        state.screenShakeIntensity > 0f -> {
            parts.add("Screen shaking")
        }
        state.streak >= 10 -> {
            parts.add("Massive combo! ${state.streak}x multiplier")
        }
        state.streak >= 5 -> {
            parts.add("Hot streak! ${state.streak}x multiplier")
        }
        state.streak >= 3 -> {
            parts.add("${state.streak}x streak building")
        }
        else -> {
            parts.add("Score: ${state.score}")
            parts.add("Distance: ${state.distance.toInt()} meters")
            parts.add("Sector: ${state.sector}")
        }
    }

    return parts.joinToString(", ")
}

/**
 * Extension to check if game is over from canvas state.
 */
private fun CanvasGameState.isGameOver(gameState: CanvasGameState = this): Boolean {
    return particle.isOutOfBounds(1080f, 2340f) && score > 0
}

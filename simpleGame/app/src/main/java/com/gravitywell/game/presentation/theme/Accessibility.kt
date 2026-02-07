package com.gravitywell.game.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Accessibility settings for the game.
 * Supports colorblind modes and high contrast for better visibility.
 */
sealed class AccessibilityMode {
    data object Normal : AccessibilityMode()
    data object HighContrast : AccessibilityMode()
    data class Protanopia(val baseColors: GameColors = GameColors()) : AccessibilityMode()
    data class Deuteranopia(val baseColors: GameColors = GameColors()) : AccessibilityMode()
    data class Tritanopia(val baseColors: GameColors = GameColors()) : AccessibilityMode()

    /**
     * Checks if this is a colorblind mode that requires palette adjustment.
     */
    val isColorBlindMode: Boolean
        get() = this is Protanopia || this is Deuteranopia || this is Tritanopia
}

/**
 * Local composition for accessibility mode.
 */
val LocalAccessibilityMode = compositionLocalOf<AccessibilityMode> { AccessibilityMode.Normal }

/**
 * Applies colorblind-friendly palette adjustments.
 */
fun Color.protanopiaAdjusted(): Color {
    // Shift reds toward green/yellow for red-blind users
    return when {
        this == Color(0xFFFF6B6B) -> Color(0xFF4ECDC4) // Coral → Teal
        this == Color(0xFFBA1A1A) -> Color(0xFF4ECDC4) // Error red → Teal
        this.red > this.green && this.red > this.blue -> {
            // Predominantly red - shift toward green
            copy(red = green.coerceAtLeast(red * 0.7f))
        }
        else -> this
    }
}

fun Color.deuteranopiaAdjusted(): Color {
    // Shift greens toward red/yellow for green-blind users
    return when {
        this == Color(0xFF4ECDC4) -> Color(0xFFFF6B6B) // Teal → Coral
        this == Color(0xFF95E1D3) -> Color(0xFFFFE66D) // Mint → Yellow
        this.green > this.red && this.green > this.blue -> {
            // Predominantly green - shift toward red
            copy(green = red.coerceAtLeast(green * 0.7f))
        }
        else -> this
    }
}

fun Color.tritanopiaAdjusted(): Color {
    // Shift blues toward green/yellow for blue-blind users
    return when {
        this == Color(0xFF8338EC) -> Color(0xFFE76F51) // Purple → Terracotta
        this == Color(0xFF00D9FF) -> Color(0xFFFFE66D) // Cyan → Yellow
        this.blue > this.red && this.blue > this.green -> {
            // Predominantly blue - shift toward green/yellow
            copy(blue = green.coerceAtLeast(blue * 0.7f))
        }
        else -> this
    }
}

/**
 * Applies high contrast adjustments to colors.
 */
fun Color.highContrast(backgroundColor: Color): Color {
    val fgLuminance = luminance()
    val bgLuminance = backgroundColor.luminance()

    // Ensure minimum 4.5:1 contrast ratio
    val contrastRatio = (fgLuminance + 0.05f) / (bgLuminance + 0.05f)

    return if (contrastRatio < 4.5f) {
        when {
            fgLuminance > bgLuminance -> Color.White
            else -> Color.Black
        }
    } else {
        this
    }
}

/**
 * Checks if color meets WCAG AA contrast requirements against background.
 */
fun Color.meetsContrastRequirement(background: Color, level: ContrastLevel = ContrastLevel.AA): Boolean {
    val fgLuminance = luminance()
    val bgLuminance = background.luminance()

    val lighter = maxOf(fgLuminance, bgLuminance)
    val darker = minOf(fgLuminance, bgLuminance)

    val contrastRatio = (lighter + 0.05f) / (darker + 0.05f)

    return when (level) {
        ContrastLevel.AA -> contrastRatio >= 4.5f
        ContrastLevel.AAA -> contrastRatio >= 7.0f
    }
}

enum class ContrastLevel {
    AA, AAA
}

/**
 * Gets accessible color that meets contrast requirements.
 */
fun Color.ensureAccessible(
    background: Color,
    level: ContrastLevel = ContrastLevel.AA
): Color {
    return if (meetsContrastRequirement(background, level)) {
        this
    } else {
        background.highContrast(this)
    }
}

/**
 * Checks if two colors have sufficient contrast for UI elements.
 */
fun verifyContrast(foreground: Color, background: Color): Boolean {
    return foreground.meetsContrastRequirement(background)
}

/**
 * Adjusts color for colorblind mode.
 */
@Composable
fun Color.accessibleColor(): Color {
    val mode = LocalAccessibilityMode.current

    return when (mode) {
        is AccessibilityMode.Protanopia -> protanopiaAdjusted()
        is AccessibilityMode.Deuteranopia -> deuteranopiaAdjusted()
        is AccessibilityMode.Tritanopia -> tritanopiaAdjusted()
        is AccessibilityMode.HighContrast -> {
            val bg = MaterialTheme.colorScheme.background
            highContrast(bg)
        }
        else -> this
    }
}

/**
 * Game color palette for colorblind mode adjustments.
 */
data class GameColors(
    val primary: Color = Color(0xFF4ECDC4),
    val secondary: Color = Color(0xFFFF6B6B),
    val tertiary: Color = Color(0xFFFFE66D),
    val accent: Color = Color(0xFF8338EC),
    val neutral: Color = Color(0xFF2C3E50)
)

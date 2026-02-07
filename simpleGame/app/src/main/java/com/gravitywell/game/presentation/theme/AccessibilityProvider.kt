package com.gravitywell.game.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.gravitywell.game.data.datasource.local.datastore.GamePreferences

/**
 * Manages accessibility mode state and persistence.
 */

/**
 * Provider for accessibility mode.
 */
@Composable
fun rememberAccessibilityMode(
    gamePreferences: GamePreferences
): AccessibilityMode {
    val colorblindMode = gamePreferences.colorblindMode.collectAsState(initial = "none")
    val highContrastMode = gamePreferences.highContrastMode.collectAsState(initial = false)

    return when (colorblindMode.value) {
        "protanopia" -> AccessibilityMode.Protanopia()
        "deuteranopia" -> AccessibilityMode.Deuteranopia()
        "tritanopia" -> AccessibilityMode.Tritanopia()
        else -> when {
            highContrastMode.value -> AccessibilityMode.HighContrast
            else -> AccessibilityMode.Normal
        }
    }
}

/**
 * Provides accessibility mode to the composition tree.
 */
@Composable
fun ProvideAccessibilityMode(
    mode: AccessibilityMode,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAccessibilityMode provides (mode as AccessibilityMode)) {
        // Apply high contrast theme if needed
        val themeColors = if (mode is AccessibilityMode.HighContrast) {
            HighContrastColors
        } else {
            null
        }

        if (themeColors != null) {
            ProvideColors(themeColors, content)
        } else {
            content()
        }
    }
}

/**
 * High contrast color palette.
 */
object HighContrastColors {
    val primary = Color.White
    val onPrimary = Color.Black
    val background = Color.Black
    val onBackground = Color.White
    val surface = Color(0xFF1C1C1C)
    val onSurface = Color.White
    val primaryContainer = Color(0xFF2C2C2C)
    val onPrimaryContainer = Color.White
    val secondary = Color(0xFF4CAF50)
    val onSecondary = Color.Black
    val error = Color(0xFFF44336)
    val onError = Color.White
}

/**
 * Color provider for dynamic theming.
 */
@Composable
fun ProvideColors(
    colors: Any, // GameColors or similar
    content: @Composable () -> Unit
) {
    // Implementation would inject custom colors into theme
    content()
}

/**
 * Accessibility preferences manager.
 */
class AccessibilityPreferences(private val gamePreferences: GamePreferences) {

    suspend fun setAccessibilityMode(mode: AccessibilityMode) {
        when (mode) {
            is AccessibilityMode.Normal -> {
                gamePreferences.setColorblindMode("none")
                gamePreferences.setHighContrastMode(false)
            }
            is AccessibilityMode.HighContrast -> {
                gamePreferences.setHighContrastMode(true)
                gamePreferences.setColorblindMode("none")
            }
            is AccessibilityMode.Protanopia -> {
                gamePreferences.setColorblindMode("protanopia")
                gamePreferences.setHighContrastMode(false)
            }
            is AccessibilityMode.Deuteranopia -> {
                gamePreferences.setColorblindMode("deuteranopia")
                gamePreferences.setHighContrastMode(false)
            }
            is AccessibilityMode.Tritanopia -> {
                gamePreferences.setColorblindMode("tritanopia")
                gamePreferences.setHighContrastMode(false)
            }
        }
    }

    fun getAccessibilityMode() = gamePreferences.colorblindMode

    fun getHighContrastMode() = gamePreferences.highContrastMode
}

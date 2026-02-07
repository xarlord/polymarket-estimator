package com.gravitywell.game.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gravitywell.game.presentation.theme.AccessibilityMode
import com.gravitywell.game.presentation.theme.LocalAccessibilityMode
import com.gravitywell.game.presentation.theme.rememberAccessibilityMode

/**
 * Accessibility settings screen.
 * Allows players to customize visual accessibility options.
 */
@Composable
fun AccessibilitySettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val accessibilityMode by rememberAccessibilityMode()

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "Accessibility",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "Visual Accessibility",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Divider()

            // Colorblind Mode Section
            ColorblindModeSection(
                selectedMode = accessibilityMode,
                onModeSelected = { mode ->
                    viewModel.setAccessibilityMode(mode)
                }
            )

            Divider()

            // High Contrast Section
            HighContrastSection(
                isEnabled = accessibilityMode is AccessibilityMode.HighContrast,
                onToggle = { enabled ->
                    viewModel.setAccessibilityMode(
                        if (enabled) AccessibilityMode.HighContrast else AccessibilityMode.Normal
                    )
                }
            )

            Divider()

            // Font Size Section
            FontSizeSection(
                currentScale = viewModel.fontScale,
                onScaleChanged = { scale ->
                    viewModel.setFontScale(scale)
                }
            )

            Divider()

            // Info Section
            InfoSection()
        }
    }
}

@Composable
private fun ColorblindModeSection(
    selectedMode: AccessibilityMode,
    onModeSelected: (AccessibilityMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Colorblind Mode",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = when (selectedMode) {
                    is AccessibilityMode.Protanopia -> "Protanopia"
                    is AccessibilityMode.Deuteranopia -> "Deuteranopia"
                    is AccessibilityMode.Tritanopia -> "Tritanopia"
                    AccessibilityMode.HighContrast -> "High Contrast"
                    else -> "None"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))

            // Normal
            ColorblindOption(
                name = "None (Default)",
                description = "Default color scheme",
                selected = selectedMode is AccessibilityMode.Normal,
                onClick = {
                    onModeSelected(AccessibilityMode.Normal)
                    expanded = false
                }
            )

            // Protanopia
            ColorblindOption(
                name = "Protanopia (Red-Blind)",
                description = "Adjusts colors for red color blindness",
                selected = selectedMode is AccessibilityMode.Protanopia,
                onClick = {
                    onModeSelected(AccessibilityMode.Protanopia())
                    expanded = false
                }
            )

            // Deuteranopia
            ColorblindOption(
                name = "Deuteranopia (Green-Blind)",
                description = "Adjusts colors for green color blindness",
                selected = selectedMode is AccessibilityMode.Deuteranopia,
                onClick = {
                    onModeSelected(AccessibilityMode.Deuteranopia())
                    expanded = false
                }
            )

            // Tritanopia
            ColorblindOption(
                name = "Tritanopia (Blue-Blind)",
                description = "Adjusts colors for blue color blindness",
                selected = selectedMode is AccessibilityMode.Tritanopia,
                onClick = {
                    onModeSelected(AccessibilityMode.Tritanopia())
                    expanded = false
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Toggle button
        AssistChip(
            onClick = { expanded = !expanded },
            label = {
                Text(if (expanded) "Show Less" else "Show Options")
            }
        )
    }
}

@Composable
private fun ColorblindOption(
    name: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderModifier = if (selected) {
        Modifier.border(
            width = 2.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(8.dp)
        )
    } else {
        Modifier
    }

    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(borderModifier)
            .background(backgroundColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    }
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HighContrastSection(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "High Contrast Mode",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Increases contrast for better visibility",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        Switch(
            checked = isEnabled,
            onCheckedChange = onToggle
        )
    }
}

@Composable
private fun FontSizeSection(
    currentScale: Float,
    onScaleChanged: (Float) -> Unit
) {
    Column {
        Text(
            text = "Font Size",
            style = MaterialTheme.typography.titleMedium
        )

        Slider(
            value = currentScale,
            onValueChange = onScaleChanged,
            valueRange = 0.8f..1.5f,
            steps = 7
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Small", style = MaterialTheme.typography.bodySmall)
            Text("Normal", style = MaterialTheme.typography.bodyMedium)
            Text("Large", style = MaterialTheme.typography.bodyLarge)
        }

        Text(
            text = "Current: ${(currentScale * 100).toInt()}%",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun InfoSection() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Accessibility Info",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "• All game elements support colorblind modes\n" +
                       "• High contrast mode enhances visibility\n" +
                       "• Font size scales from 80% to 150%\n" +
                       "• All controls are reachable one-handed\n" +
                       "• Tap targets meet 48dp minimum size",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

// Extension to apply conditional modifier
private fun Modifier.thenIf(condition: Boolean, modifier: Modifier.() -> Modifier): Modifier {
    return if (condition) {
        this.then(modifier())
    } else {
        this
    }
}

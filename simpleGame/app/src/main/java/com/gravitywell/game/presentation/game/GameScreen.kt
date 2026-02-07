package com.gravitywell.game.presentation.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gravitywell.game.presentation.game.canvas.GameCanvas

/**
 * Game screen with canvas rendering and tap controls.
 */
@Composable
fun GameScreen(
    onGameOver: (Int, Boolean) -> Unit,
    viewModel: GameViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.startGame()
    }

    LaunchedEffect(viewModel.isGameOver()) {
        if (viewModel.isGameOver()) {
            val gameState = viewModel.getGameState()
            val score = gameState.score
            if (score > 0) {
                // Check high score
                val currentHigh = viewModel.getGameState().score
                onGameOver(score, score > 0)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (!uiState.isPaused) {
                            viewModel.onTap()
                        }
                    }
                )
            }
    ) {
        // Game Canvas with full rendering
        GameCanvas(
            state = uiState.canvasState,
            modifier = Modifier.fillMaxSize()
        )

        // Score Display (overlay text)
        if (!viewModel.isGameOver()) {
            Text(
                text = "${uiState.canvasState.score}",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            )
        }

        // Distance Display
        if (!viewModel.isGameOver()) {
            Text(
                text = "${uiState.canvasState.distance.toInt()}m",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp, 80.dp)
            )
        }

        // Sector Display
        if (!viewModel.isGameOver()) {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Text(
                    text = "S${uiState.canvasState.sector}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Pause Button
        if (!viewModel.isGameOver()) {
            IconButton(
                onClick = viewModel::togglePause,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp, 80.dp)
            ) {
                Icon(
                    imageVector = if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (uiState.isPaused) "Resume" else "Pause",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // Paused Overlay
        if (uiState.isPaused) {
            PausedOverlay(onResume = viewModel::togglePause)
        }
    }
}

@Composable
private fun PausedOverlay(
    onResume: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "PAUSED",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )

            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.size(200.dp, 64.dp)
            ) {
                Text(
                    "RESUME",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

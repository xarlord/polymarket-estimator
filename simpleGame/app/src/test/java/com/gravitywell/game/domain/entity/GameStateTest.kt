package com.gravitywell.game.domain.entity

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("GameState Tests")
class GameStateTest {

    @Nested
    @DisplayName("Status checks")
    inner class StatusChecks {

        @Test
        fun `isPlaying returns true when status is PLAYING`() {
            val state = GameState(status = GameStatus.PLAYING)
            assertTrue(state.isPlaying)
        }

        @Test
        fun `isPlaying returns false when status is not PLAYING`() {
            GameStatus.entries
                .filter { it != GameStatus.PLAYING }
                .forEach { status ->
                    val state = GameState(status = status)
                    assertFalse(state.isPlaying, "Expected false for status: $status")
                }
        }

        @Test
        fun `isPaused returns true when status is PAUSED`() {
            val state = GameState(status = GameStatus.PAUSED)
            assertTrue(state.isPaused)
        }

        @Test
        fun `isPaused returns false when status is not PAUSED`() {
            GameStatus.entries
                .filter { it != GameStatus.PAUSED }
                .forEach { status ->
                    val state = GameState(status = status)
                    assertFalse(state.isPaused, "Expected false for status: $status")
                }
        }

        @Test
        fun `isGameOver returns true when status is GAME_OVER`() {
            val state = GameState(status = GameStatus.GAME_OVER)
            assertTrue(state.isGameOver)
        }

        @Test
        fun `isReady returns true when status is READY`() {
            val state = GameState(status = GameStatus.READY)
            assertTrue(state.isReady)
        }
    }

    @Nested
    @DisplayName("shouldEndGame")
    inner class ShouldEndGame {

        @Test
        fun `returns false when not playing`() {
            val state = GameState(
                status = GameStatus.READY,
                particle = Particle(x = -100f)
            )
            assertFalse(state.shouldEndGame())
        }

        @Test
        fun `returns false when playing and particle in bounds`() {
            val state = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 500f, y = 1000f)
            )
            assertFalse(state.shouldEndGame())
        }

        @Test
        fun `returns true when playing and particle out of bounds left`() {
            val state = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = -20f, y = 1000f)
            )
            assertTrue(state.shouldEndGame())
        }

        @Test
        fun `returns true when playing and particle out of bounds right`() {
            val state = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 1100f, y = 1000f)
            )
            assertTrue(state.shouldEndGame())
        }

        @Test
        fun `returns true when playing and particle out of bounds top`() {
            val state = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 500f, y = -20f)
            )
            assertTrue(state.shouldEndGame())
        }

        @Test
        fun `returns true when playing and particle out of bounds bottom`() {
            val state = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 500f, y = 2360f)
            )
            assertTrue(state.shouldEndGame())
        }
    }

    @Nested
    @DisplayName("getComboMultiplier")
    inner class GetComboMultiplier {

        @Test
        fun `returns 1x multiplier for streak 0-2`() {
            listOf(0, 1, 2).forEach { streak ->
                val state = GameState(streak = streak)
                assertEquals(1.0f, state.getComboMultiplier(), "Failed for streak: $streak")
            }
        }

        @Test
        fun `returns 1-2x multiplier for streak 3-4`() {
            listOf(3, 4).forEach { streak ->
                val state = GameState(streak = streak)
                assertEquals(1.2f, state.getComboMultiplier(), "Failed for streak: $streak")
            }
        }

        @Test
        fun `returns 1-5x multiplier for streak 5-9`() {
            listOf(5, 6, 7, 8, 9).forEach { streak ->
                val state = GameState(streak = streak)
                assertEquals(1.5f, state.getComboMultiplier(), "Failed for streak: $streak")
            }
        }

        @Test
        fun `returns 2x multiplier for streak 10+`() {
            listOf(10, 15, 20, 100).forEach { streak ->
                val state = GameState(streak = streak)
                assertEquals(2.0f, state.getComboMultiplier(), "Failed for streak: $streak")
            }
        }
    }

    @Nested
    @DisplayName("Immutability")
    inner class Immutability {

        @Test
        fun `copy returns new instance`() {
            val original = GameState()
            val copy = original.copy(score = 100)
            assertTrue(original !== copy)
            assertEquals(0, original.score)
            assertEquals(100, copy.score)
        }
    }
}

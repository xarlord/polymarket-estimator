package com.gravitywell.game.domain.usecase

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("StartGameUseCase Tests")
class StartGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val useCase = StartGameUseCase(repository)

    @Test
    fun `transitions game from READY to PLAYING`() = runTest {
        val initialState = GameState(status = GameStatus.READY)
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(GameStatus.PLAYING, result.status)
    }

    @Test
    fun `resets game time to zero`() = runTest {
        val initialState = GameState(gameTimeMillis = 5000L)
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(0L, result.gameTimeMillis)
    }

    @Test
    fun `preserves score and distance when starting`() = runTest {
        val initialState = GameState(score = 100, distance = 500f)
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(100, result.score)
        assertEquals(500f, result.distance)
    }
}

@DisplayName("PauseGameUseCase Tests")
class PauseGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val useCase = PauseGameUseCase(repository)

    @Test
    fun `transitions game from PLAYING to PAUSED`() = runTest {
        val initialState = GameState(status = GameStatus.PLAYING)
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(GameStatus.PAUSED, result.status)
    }

    @Test
    fun `does not modify other game state properties`() = runTest {
        val initialState = GameState(
            status = GameStatus.PLAYING,
            score = 100,
            particle = Particle(x = 500f, y = 1000f)
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(100, result.score)
        assertEquals(500f, result.particle.x)
        assertEquals(1000f, result.particle.y)
    }
}

@DisplayName("ResumeGameUseCase Tests")
class ResumeGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val useCase = ResumeGameUseCase(repository)

    @Test
    fun `transitions game from PAUSED to PLAYING`() = runTest {
        val initialState = GameState(status = GameStatus.PAUSED)
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(GameStatus.PLAYING, result.status)
    }
}

@DisplayName("EndGameUseCase Tests")
class EndGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val useCase = EndGameUseCase(repository)

    @Test
    fun `transitions game to GAME_OVER`() = runTest {
        val playingState = GameState(status = GameStatus.PLAYING, score = 100)
        repository.updateGameState(playingState)

        val result = useCase(playingState, isNewHighScore = false)

        assertEquals(GameStatus.GAME_OVER, result.status)
    }

    @Test
    fun `saves high score when isNewHighScore is true`() = runTest {
        val playingState = GameState(status = GameStatus.PLAYING, score = 500)
        repository.updateGameState(playingState)

        useCase(playingState, isNewHighScore = true)

        assertEquals(500, repository.getHighScore())
    }

    @Test
    fun `does not save high score when isNewHighScore is false`() = runTest {
        repository.setHighScore(1000)
        val playingState = GameState(status = GameStatus.PLAYING, score = 500)
        repository.updateGameState(playingState)

        useCase(playingState, isNewHighScore = false)

        assertEquals(1000, repository.getHighScore())
    }
}

@DisplayName("GravityReversalUseCase Tests")
class GravityReversalUseCaseTest {
    private val repository = FakeGameRepository()
    private val useCase = GravityReversalUseCase(repository)

    @Test
    fun `reverses gravity direction from DOWN to UP`() = runTest {
        val initialState = GameState(
            status = GameStatus.PLAYING,
            particle = Particle(gravityDirection = GravityDirection.DOWN)
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(GravityDirection.UP, result.particle.gravityDirection)
    }

    @Test
    fun `reverses gravity direction from UP to DOWN`() = runTest {
        val initialState = GameState(
            status = GameStatus.PLAYING,
            particle = Particle(gravityDirection = GravityDirection.UP)
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(GravityDirection.DOWN, result.particle.gravityDirection)
    }

    @Test
    fun `does not modify gravity when game is not playing`() = runTest {
        val initialState = GameState(
            status = GameStatus.PAUSED,
            particle = Particle(gravityDirection = GravityDirection.DOWN)
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(GravityDirection.DOWN, result.particle.gravityDirection)
    }

    @Test
    fun `preserves particle position when reversing gravity`() = runTest {
        val initialState = GameState(
            status = GameStatus.PLAYING,
            particle = Particle(
                x = 500f,
                y = 1000f,
                gravityDirection = GravityDirection.DOWN
            )
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertEquals(500f, result.particle.x)
        assertEquals(1000f, result.particle.y)
    }
}

@DisplayName("BoostUseCase Tests")
class BoostUseCaseTest {
    private val repository = FakeGameRepository()
    private val useCase = BoostUseCase(repository)

    @Test
    fun `applies downward boost when gravity is DOWN`() = runTest {
        val initialState = GameState(
            status = GameStatus.PLAYING,
            particle = Particle(
                velocityY = 100f,
                gravityDirection = GravityDirection.DOWN
            )
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertTrue(result.particle.velocityY > 100f, "Expected increased downward velocity")
    }

    @Test
    fun `applies upward boost when gravity is UP`() = runTest {
        val initialState = GameState(
            status = GameStatus.PLAYING,
            particle = Particle(
                velocityY = -100f,
                gravityDirection = GravityDirection.UP
            )
        )
        repository.updateGameState(initialState)

        val result = useCase(initialState)

        assertTrue(result.particle.velocityY < -100f, "Expected increased upward velocity")
    }
}

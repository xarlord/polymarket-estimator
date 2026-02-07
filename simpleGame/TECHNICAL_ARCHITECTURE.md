# Technical Architecture - Android Game with 100% Test Coverage

**Project**: Simple yet engaging Android game
**Goal**: Design for 100% test coverage with Clean Architecture
**Last Updated**: 2026-02-06

---

## Tech Stack

### Framework
**Choice: Jetpack Compose + Canvas API**

**Rationale:**
- **Native Android UI**: Full Kotlin interoperability, no JNI bridge overhead
- **First-class Testing Support**: Official testing APIs with excellent tooling ([Android Developers Compose Testing](https://developer.android.com/develop/ui/compose/testing))
- **Code Coverage Enablement**: Full JaCoCo support for UI tests ([Stack Overflow discussion](https://stackoverflow.com/questions/70762398/how-to-get-code-coverage-for-compose-ui-tests))
- **Flexibility**: Canvas API provides sufficient performance for 2D casual games
- **Compose Testing 2025**: Mature ecosystem with comprehensive guides ([Medium Compose Testing](https://medium.com/deemaze-software/testing-in-jetpack-compose-90674052b48c))
- **State Management**: Declarative UI perfect for state-driven games

**Alternative Considered: libGDX**
- ❌ Testing challenges with OpenGL dependencies ([libGDX unit testing Reddit](https://www.reddit.com/r/libgdx/comments/1gust7x/how_to_make_unit_tests_for_libgdx_project/))
- ❌ Headless backend limitations ([GitHub issue #5995](https://github.com/libgdx/libgdx/issues/5995))
- ✅ Better for complex 2D/3D games (not needed here)

### Language
- **Kotlin 2.1.0** (latest stable)
- **Coroutines**: For async operations and game loops
- **Flow**: For reactive state management

### Dependency Injection
- **Hilt 2.52** (Android-optimized DI)
- Rationale: Compile-time safety, Android integration, test module support

### Architecture
- **Clean Architecture** (Domain/Data/Presentation layers)
- **MVI** (Model-View-Intent) for UI state management
- **Repository Pattern** for data access

---

## Project Structure

```
simpleGame/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/simplegame/
│   │   │   │   ├── domain/
│   │   │   │   │   ├── model/
│   │   │   │   │   │   ├── GameState.kt
│   │   │   │   │   │   ├── PlayerState.kt
│   │   │   │   │   │   ├── GameConfig.kt
│   │   │   │   │   │   └── GameEvent.kt
│   │   │   │   │   ├── usecase/
│   │   │   │   │   │   ├── InitializeGameUseCase.kt
│   │   │   │   │   │   ├── UpdateGameStateUseCase.kt
│   │   │   │   │   │   ├── ProcessInputUseCase.kt
│   │   │   │   │   │   ├── CalculateScoreUseCase.kt
│   │   │   │   │   │   └── CheckWinConditionUseCase.kt
│   │   │   │   │   ├── repository/
│   │   │   │   │   │   ├── GameRepository.kt
│   │   │   │   │   │   └── ScoreRepository.kt
│   │   │   │   │   └── service/
│   │   │   │   │       ├── GameEngine.kt
│   │   │   │   │       ├── PhysicsEngine.kt
│   │   │   │   │       └── CollisionDetector.kt
│   │   │   │   ├── data/
│   │   │   │   │   ├── repository/
│   │   │   │   │   │   ├── GameRepositoryImpl.kt
│   │   │   │   │   │   └── ScoreRepositoryImpl.kt
│   │   │   │   │   ├── datasource/
│   │   │   │   │   │   ├── local/
│   │   │   │   │   │   │   ├── GameDatabase.kt
│   │   │   │   │   │   │   ├── GameStateDao.kt
│   │   │   │   │   │   │   └── ScoreDao.kt
│   │   │   │   │   │   └── remote/
│   │   │   │   │   │       └── LeaderboardApi.kt
│   │   │   │   │   └── mapper/
│   │   │   │   │       ├── GameStateMapper.kt
│   │   │   │   │       └── ScoreMapper.kt
│   │   │   │   ├── presentation/
│   │   │   │   │   ├── game/
│   │   │   │   │   │   ├── GameScreen.kt
│   │   │   │   │   │   ├── GameViewModel.kt
│   │   │   │   │   │   ├── GameContract.kt
│   │   │   │   │   │   └── components/
│   │   │   │   │   │       ├── GameCanvas.kt
│   │   │   │   │   │       ├── ScoreDisplay.kt
│   │   │   │   │   │       ├── GameControls.kt
│   │   │   │   │   │       └── PauseMenu.kt
│   │   │   │   │   ├── menu/
│   │   │   │   │   │   ├── MainMenuScreen.kt
│   │   │   │   │   │   └── MainMenuViewModel.kt
│   │   │   │   │   ├── common/
│   │   │   │   │   │   ├── ui/
│   │   │   │   │   │   │   ├── theme/
│   │   │   │   │   │   │   │   ├── Color.kt
│   │   │   │   │   │   │   │   ├── Type.kt
│   │   │   │   │   │   │   │   └── Theme.kt
│   │   │   │   │   │   │   └── components/
│   │   │   │   │   │   │       ├── Button.kt
│   │   │   │   │   │   │       ├── Dialog.kt
│   │   │   │   │   │   │       └── ProgressBar.kt
│   │   │   │   │   │   └── navigation/
│   │   │   │   │   │       └── NavGraph.kt
│   │   │   │   │   └── di/
│   │   │   │   │       ├── AppModule.kt
│   │   │   │   │       ├── ViewModelModule.kt
│   │   │   │   │       └── RepositoryModule.kt
│   │   │   │   ├── MainActivity.kt
│   │   │   │   └── GameApplication.kt
│   │   │   ├── res/
│   │   │   │   ├── values/
│   │   │   │   ├── drawable/
│   │   │   │   └── raw/
│   │   │   └── AndroidManifest.xml
│   │   ├── test/
│   │   │   └── java/com/simplegame/
│   │   │       ├── domain/
│   │   │       │   ├── usecase/
│   │   │       │   │   ├── InitializeGameUseCaseTest.kt
│   │   │       │   │   ├── UpdateGameStateUseCaseTest.kt
│   │   │       │   │   ├── ProcessInputUseCaseTest.kt
│   │   │       │   │   ├── CalculateScoreUseCaseTest.kt
│   │   │       │   │   └── CheckWinConditionUseCaseTest.kt
│   │   │       │   ├── service/
│   │   │       │   │   ├── GameEngineTest.kt
│   │   │       │   │   ├── PhysicsEngineTest.kt
│   │   │       │   │   └── CollisionDetectorTest.kt
│   │   │       │   └── model/
│   │   │       │       └── GameStateTest.kt
│   │   │       ├── data/
│   │   │       │   ├── repository/
│   │   │       │   │   ├── GameRepositoryImplTest.kt
│   │   │       │   │   └── ScoreRepositoryImplTest.kt
│   │   │       │   ├── mapper/
│   │   │       │   │   ├── GameStateMapperTest.kt
│   │   │       │   │   └── ScoreMapperTest.kt
│   │   │       │   └── datasource/
│   │   │       │       └── local/
│   │   │       │           ├── GameStateDaoTest.kt
│   │   │       │           └── ScoreDaoTest.kt
│   │   │       ├── presentation/
│   │   │       │   ├── game/
│   │   │       │   │   ├── GameViewModelTest.kt
│   │   │       │   │   └── GameContractTest.kt
│   │   │       │   └── menu/
│   │   │       │       └── MainMenuViewModelTest.kt
│   │   │       └── util/
│   │   │           ├── FlowTestUtils.kt
│   │   │           └── GameTestFactory.kt
│   │   ├── androidTest/
│   │   │   └── java/com/simplegame/
│   │   │       ├── presentation/
│   │   │       │   ├── game/
│   │   │       │   │   ├── GameScreenTest.kt
│   │   │       │   │   └── components/
│   │   │       │   │       ├── GameCanvasTest.kt
│   │   │       │   │       ├── ScoreDisplayTest.kt
│   │   │       │   │       └── GameControlsTest.kt
│   │   │       │   ├── menu/
│   │   │       │   │   └── MainMenuScreenTest.kt
│   │   │       │   └── common/
│   │   │       │       └── ui/
│   │   │       │           └── components/
│   │   │       │               ├── ButtonTest.kt
│   │.│       │       │               └── DialogTest.kt
│   │   │       ├── integration/
│   │   │       │   ├── GameFlowIntegrationTest.kt
│   │   │       │   ├── PersistenceIntegrationTest.kt
│   │   │       │   └── ScoringIntegrationTest.kt
│   │   │       ├── gameplay/
│   │   │       │   ├── GameLoopTest.kt
│   │   │       │   ├── PhysicsSimulationTest.kt
│   │.│       │       │   ├── InputResponseTest.kt
│   │   │       │   └── StateTransitionTest.kt
│   │   │       └── e2e/
│   │.│           │   ├── CriticalUserFlowsTest.kt
│   │.│           │   ├── NewPlayerFlowTest.kt
│   │.│           │   └── GameSessionFlowTest.kt
│   │   └── build.gradle.kts
│   └── build.gradle.kts
├── buildSrc/
│   └── build.gradle.kts
├── gradle/
│   └── wrapper/
│       └── gradle-wrapper.properties
├── .github/
│   └── workflows/
│       ├── ci.yml
│       ├── test-coverage.yml
│       └── release.yml
├── config/
│   ├── detekt/
│   │   └── detekt.yml
│   └── ktlint/
│       └── .editorconfig
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## Testing Strategy

### Overview

Based on research findings, the industry consensus recommends **80%+ coverage for business logic**, with 100% coverage achievable in the domain layer through proper separation of concerns ([Kodeco TDD Guide](https://www.kodeco.com/books/android-test-driven-development-by-tutorials/v2.0/chapters/2-what-is-a-test), [Reddit AndroidDev](https://www.reddit.com/r/androiddev/comments/1bc99ve/how_practical_are_unit_tests_in_android/)).

**Coverage Targets by Layer:**

| Layer | Coverage Target | Rationale |
|-------|----------------|-----------|
| **Domain** | **95-100%** | Pure business logic, no Android dependencies ([ProAndroidDev](https://proandroiddev.com/app-architecture-junit-tests-ec416827f071)) |
| **Data** | **80-90%** | Repository + DataSource, moderate Android dependencies |
| **Presentation** | **70-80%** | ViewModel (unit) + UI (instrumented), focus on critical paths |

---

### Unit Tests (Target: 60% of total tests)

**Purpose**: Test business logic in isolation, no Android framework dependencies.

**Framework Stack:**
- **JUnit 5** - Test runner
- **MockK** - Mocking framework (Kotlin-first, cleaner than Mockito) ([Medium Guide](https://medium.com/@chetanshingare2991/a-complete-guide-to-unit-testing-viewmodels-in-android-using-mockk-a80806d69a81))
- **Turbine** - Flow testing ("Always use Turbine when testing Kotlin Flows" - [KMP Ship 2025](https://www.kmpship.app/blog/kotlin-multiplatform-testing-guide-2025))
- **AssertK** - Fluent assertions
- **kotlinx-coroutines-test** - Test dispatchers

**What to Test:**

**Domain Layer (100% coverage):**
```kotlin
// Example: GameStateTest.kt
class GameStateTest {
    @Test
    fun `initial state should have zero score and active status`() {
        val state = GameState.initial()

        assertThat(state.score).isEqualTo(0)
        assertThat(state.status).isEqualTo(GameStatus.ACTIVE)
        assertThat(state.level).isEqualTo(1)
    }

    @Test
    fun `adding points should increase score`() {
        val initialState = GameState.initial()
        val updatedState = initialState.addScore(100)

        assertThat(updatedState.score).isEqualTo(100)
        assertThat(initialState.score).isEqualTo(0) // Immutability verified
    }

    @Test
    fun `should detect win condition when score exceeds threshold`() {
        val state = GameState.initial().copy(score = WIN_THRESHOLD + 1)

        assertThat(state.isWinConditionMet()).isTrue()
    }
}
```

**Use Cases:**
```kotlin
// Example: CalculateScoreUseCaseTest.kt
class CalculateScoreUseCaseTest {
    private lateinit var useCase: CalculateScoreUseCase

    @BeforeEach
    fun setup() {
        useCase = CalculateScoreUseCase()
    }

    @Test
    fun `should calculate base score correctly`() = runTest {
        val input = ScoreInput(
            basePoints = 100,
            multiplier = 1.0,
            timeBonus = 0
        )

        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(100)
        assertThat(result.breakdown.basePoints).isEqualTo(100)
    }

    @Test
    fun `should apply combo multiplier correctly`() = runTest {
        val input = ScoreInput(
            basePoints = 100,
            multiplier = 2.5,
            timeBonus = 0
        )

        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(250)
    }
}
```

**Game Engine Services:**
```kotlin
// Example: PhysicsEngineTest.kt
class PhysicsEngineTest {
    private lateinit var physicsEngine: PhysicsEngine

    @BeforeEach
    fun setup() {
        physicsEngine = PhysicsEngine(
            gravity = Vector2(0f, 9.8f),
            friction = 0.95f
        )
    }

    @Test
    fun `should apply gravity to velocity`() {
        val entity = GameObject(
            position = Vector2(0f, 0f),
            velocity = Vector2(0f, 0f),
            mass = 1.0f
        )

        val updated = physicsEngine.applyPhysics(entity, deltaTime = 1.0f)

        assertThat(updated.velocity.y).isGreaterThan(0f)
        assertThat(updated.velocity.x).isEqualTo(0f)
    }

    @Test
    fun `should detect ground collision`() {
        val entity = GameObject(
            position = Vector2(0f, 100f),
            velocity = Vector2(0f, -10f),
            mass = 1.0f
        )
        val ground = GameObject(
            position = Vector2(0f, 0f),
            bounds = Bounds(1000f, 10f)
        )

        val collision = physicsEngine.checkCollision(entity, ground)

        assertThat(collision).isNotNull()
        assertThat(collision!!.normal).isEqualTo(Vector2(0f, 1f))
    }
}
```

**ViewModel Tests:**
```kotlin
// Example: GameViewModelTest.kt
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private lateinit var viewModel: GameViewModel
    private lateinit var fakeGameRepository: FakeGameRepository
    private lateinit var testDispatcher: StandardTestDispatcher

    @BeforeEach
    fun setup() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeGameRepository = FakeGameRepository()
        viewModel = GameViewModel(
            initializeGameUseCase = InitializeGameUseCase(fakeGameRepository),
            updateGameStateUseCase = UpdateGameStateUseCase(fakeGameRepository),
            processInputUseCase = ProcessInputUseCase(fakeGameRepository)
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be loading`() = runTest {
        val initialState = viewModel.state.value

        assertThat(initialState).isInstanceOf(GameContract.State.Loading::class.java)
    }

    @Test
    fun `on Initialize intent should emit Playing state`() = runTest {
        viewModel.onIntent(GameContract.Intent.Initialize)

        val states = viewModel.state.testIn(this)
        states.awaitItem() // Loading
        val playingState = states.awaitItem()

        assertThat(playingState).isInstanceOf(GameContract.State.Playing::class.java)
        assertThat((playingState as GameContract.State.Playing).score).isEqualTo(0)
    }

    @Test
    fun `on PlayerMove intent should update game state`() = runTest {
        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onIntent(GameContract.Intent.PlayerMove(x = 100f, y = 200f))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value as GameContract.State.Playing
        assertThat(state.playerPosition).isEqualTo(Vector2(100f, 200f))
    }
}
```

---

### UI Tests (Target: 20% of total tests)

**Purpose**: Verify UI rendering, user interactions, and integration with ViewModels.

**Framework Stack:**
- **Compose Testing** - UI testing for Jetpack Compose ([Official Docs](https://developer.android.com/develop/ui/compose/testing))
- **Compose UI Test Rules** - `ComposeTestRule`, `createComposeRule()`
- **Semantics** - Accessibility and interaction testing

**What to Test:**

**Screen Components:**
```kotlin
// Example: GameScreenTest.kt
class GameScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `should display loading state initially`() {
        val viewModel = GameViewModel(FakeUseCases())

        composeTestRule.setContent {
            GameScreen(viewModel = viewModel)
        }

        composeTestRule
            .onNodeWithText("Loading...")
            .assertIsDisplayed()
    }

    @Test
    fun `should display game canvas in playing state`() {
        val viewModel = GameViewModel(FakeUseCases())
        composeTestRule.setContent {
            GameScreen(viewModel = viewModel)
        }

        // Wait for playing state
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.state.value is GameContract.State.Playing
        }

        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("ScoreDisplay")
            .assertIsDisplayed()
            .assertTextContains("Score: 0")
    }

    @Test
    fun `tap on canvas should trigger player move`() {
        val viewModel = GameViewModel(FakeUseCases())
        composeTestRule.setContent {
            GameScreen(viewModel = viewModel)
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.state.value is GameContract.State.Playing
        }

        composeTestRule
            .onNodeWithTag("GameCanvas")
            .performTouchInput {
                click(offset = Offset(100f, 200f))
            }

        verify { viewModel.onIntent(GameContract.Intent.PlayerMove(100f, 200f)) }
    }
}
```

**Custom Components:**
```kotlin
// Example: GameControlsTest.kt
class GameControlsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `pause button should be visible and clickable`() {
        var pauseClicked = false

        composeTestRule.setContent {
            GameControls(
                onPause = { pauseClicked = true },
                isPaused = false
            )
        }

        composeTestRule
            .onNodeWithContentDescription("Pause Game")
            .assertIsDisplayed()
            .performClick()

        assertThat(pauseClicked).isTrue()
    }

    @Test
    fun `controls should be disabled when game is paused`() {
        composeTestRule.setContent {
            GameControls(
                onPause = {},
                isPaused = true
            )
        }

        composeTestRule
            .onNodeWithContentDescription("Pause Game")
            .assertIsNotEnabled()
    }
}
```

---

### Integration Tests (Target: 10% of total tests)

**Purpose**: Verify interactions between layers (repository + use cases + ViewModel).

**Framework Stack:**
- **AndroidX Test** - Instrumented test framework
- **Hilt Testing** - Dependency injection for tests
- **Room Testing** - In-memory database
- **Robolectric** - Android framework simulation

**What to Test:**

**Repository + Use Case Integration:**
```kotlin
// Example: ScoringIntegrationTest.kt
@HiltAndroidTest
class ScoringIntegrationTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var scoreRepository: ScoreRepository

    @Inject
    lateinit var calculateScoreUseCase: CalculateScoreUseCase

    @Inject
    lateinit var saveScoreUseCase: SaveScoreUseCase

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun `should calculate and persist score correctly`() = runTest {
        val input = ScoreInput(
            basePoints = 100,
            multiplier = 2.0,
            timeBonus = 50
        )

        // Calculate
        val result = calculateScoreUseCase(input)
        assertThat(result.totalScore).isEqualTo(250)

        // Save
        saveScoreUseCase(result.toScoreEntity())

        // Retrieve and verify
        val saved = scoreRepository.getHighScores()
        assertThat(saved).hasSize(1)
        assertThat(saved[0].totalScore).isEqualTo(250)
    }
}
```

**Persistence Integration:**
```kotlin
// Example: PersistenceIntegrationTest.kt
@HiltAndroidTest
class PersistenceIntegrationTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var database: GameDatabase

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `should save and restore game state`() = runTest {
        val originalState = GameState(
            score = 1500,
            level = 5,
            playerPosition = Vector2(100f, 200f),
            status = GameStatus.PAUSED
        )

        // Save
        gameRepository.saveGameState(originalState)

        // Clear state (simulate app restart)
        gameRepository.clearGameState()

        // Restore
        val restored = gameRepository.getGameState()

        assertThat(restored).isNotNull()
        assertThat(restored!!.score).isEqualTo(1500)
        assertThat(restored.level).isEqualTo(5)
        assertThat(restored.playerPosition).isEqualTo(Vector2(100f, 200f))
        assertThat(restored.status).isEqualTo(GameStatus.PAUSED)
    }
}
```

---

### E2E Tests (Target: 5% of total tests)

**Purpose**: Verify critical user flows from start to finish.

**Framework Stack:**
- **Compose Testing** - Full UI interaction
- **Hilt Testing** - Full dependency injection
- **AndroidX Test** - Activity and context management

**Critical User Flows:**

```kotlin
// Example: CriticalUserFlowsTest.kt
@HiltAndroidTest
class CriticalUserFlowsTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    @Before
    fun setup() {
        hiltRule.inject()
        // Clear any existing data
        runBlocking { gameRepository.clearAllData() }
    }

    @Test
    fun `new player should complete first game session`() {
        // 1. Launch app
        composeTestRule.setContent {
            SimpleGameTheme {
                SimpleGameNavGraph()
            }
        }

        // 2. Should see main menu
        composeTestRule
            .onNodeWithText("Play")
            .assertIsDisplayed()

        // 3. Tap Play
        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        // 4. Should see game screen
        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()

        // 5. Make some moves
        composeTestRule.onNodeWithTag("GameCanvas")
            .performTouchInput { click(Offset(100f, 200f)) }
            .performTouchInput { click(Offset(200f, 300f)) }
            .performTouchInput { click(Offset(300f, 400f)) }

        // 6. Score should increase
        composeTestRule
            .onNodeWithTag("ScoreDisplay")
            .assertTextContains("Score:")

        // 7. Pause game
        composeTestRule
            .onNodeWithContentDescription("Pause Game")
            .performClick()

        // 8. Should see pause menu
        composeTestRule
            .onNodeWithText("Resume")
            .assertIsDisplayed()

        // 9. Resume and continue playing
        composeTestRule
            .onNodeWithText("Resume")
            .performClick()

        // 10. Verify game state was preserved
        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()
    }
}
```

```kotlin
// Example: GameSessionFlowTest.kt
@HiltAndroidTest
class GameSessionFlowTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `should handle game over and restart`() {
        composeTestRule.setContent {
            SimpleGameTheme {
                SimpleGameNavGraph()
            }
        }

        // Start game
        composeTestRule.onNodeWithText("Play").performClick()

        // Simulate game over (via ViewModel injection or test double)
        // ... trigger game over condition

        // Should see game over screen
        composeTestRule
            .onNodeWithText("Game Over")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Final Score:")
            .assertIsDisplayed()

        // Tap Play Again
        composeTestRule
            .onNodeWithText("Play Again")
            .performClick()

        // Should start new game
        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("ScoreDisplay")
            .assertTextContains("Score: 0")
    }
}
```

---

### Gameplay Tests (Target: 5% of total tests)

**Purpose**: Verify game mechanics, physics, and state transitions work correctly.

**Framework Stack:**
- **AndroidX Test** - Instrumented tests
- **Compose Testing** - Visual verification
- **Custom Test Helpers** - Game-specific assertions

**What to Test:**

Based on mobile game testing best practices ([The Guide to Mobile Game Testing](https://sandra-parker.medium.com/the-guide-to-mobile-game-testing-types-techniques-challenges-and-more-a01ddf30027a), [Mobile Game Testing Checklist](https://qawerk.com/blog/mobile-game-testing-detailed-qa-checklist/)):

```kotlin
// Example: GameLoopTest.kt
@HiltAndroidTest
class GameLoopTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var gameEngine: GameEngine

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun `game loop should update state at 60 FPS`() = runTest {
        var frameCount = 0
        val maxFrames = 60 // 1 second at 60 FPS
        val startTime = System.currentTimeMillis()

        gameEngine.start { frameState ->
            frameCount++

            // Verify frame timing
            val currentTime = System.currentTimeMillis()
            val elapsed = currentTime - startTime
            val expectedFrameTime = frameCount * 16.67 // ~16.67ms per frame

            assertThat(elapsed).isCloseTo(expectedFrameTime, within(50.0))

            if (frameCount >= maxFrames) {
                gameEngine.stop()
            }
        }

        delay(2000) // Wait for loop to complete

        assertThat(frameCount).isGreaterThanOrEqualTo(60)
    }
}
```

```kotlin
// Example: PhysicsSimulationTest.kt
@HiltAndroidTest
class PhysicsSimulationTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var physicsEngine: PhysicsEngine

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun `object should fall with gravity and bounce`() {
        val ball = GameObject(
            position = Vector2(0f, 100f),
            velocity = Vector2(0f, 0f),
            restitution = 0.8f, // Bounciness
            mass = 1.0f
        )

        val ground = GameObject(
            position = Vector2(0f, 0f),
            bounds = Bounds(1000f, 10f),
            isStatic = true
        )

        // Simulate multiple physics steps
        var currentState = ball
        repeat(10) { step ->
            currentState = physicsEngine.update(
                currentState,
                listOf(ground),
                deltaTime = 0.016f // 60 FPS
            )

            if (step == 0) {
                // After first step, should be falling
                assertThat(currentState.velocity.y).isGreaterThan(0f)
            }
        }

        // After multiple steps, should have bounced
        assertThat(currentState.velocity.y).isLessThan(0f)
    }

    @Test
    fun `should detect and resolve collision between two objects`() {
        val object1 = GameObject(
            position = Vector2(0f, 0f),
            bounds = Bounds(50f, 50f),
            velocity = Vector2(10f, 0f),
            mass = 1.0f
        )

        val object2 = GameObject(
            position = Vector2(60f, 0f),
            bounds = Bounds(50f, 50f),
            velocity = Vector2(0f, 0f),
            mass = 1.0f
        )

        val result = physicsEngine.resolveCollision(object1, object2)

        assertThat(result.collisionDetected).isTrue()
        assertThat(result.object1AfterCollision.velocity.x).isLessThan(10f)
        assertThat(result.object2AfterCollision.velocity.x).isGreaterThan(0f)
    }
}
```

```kotlin
// Example: StateTransitionTest.kt
@HiltAndroidTest
class StateTransitionTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var gameStateMachine: GameStateMachine

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun `should transition from active to paused on pause event`() {
        gameStateMachine.start()

        assertThat(gameStateMachine.currentState).isEqualTo(GameStatus.ACTIVE)

        gameStateMachine.handleEvent(GameEvent.PAUSE)

        assertThat(gameStateMachine.currentState).isEqualTo(GameStatus.PAUSED)
    }

    @Test
    fun `should not accept input when game is paused`() {
        gameStateMachine.start()
        gameStateMachine.handleEvent(GameEvent.PAUSE)

        val canAcceptInput = gameStateMachine.canAcceptInput()

        assertThat(canAcceptInput).isFalse()
    }

    @Test
    fun `should transition to game over when lives reach zero`() {
        gameStateMachine.start()

        repeat(3) {
            gameStateMachine.handleEvent(GameEvent.PLAYER_DIED)
        }

        assertThat(gameStateMachine.currentState).isEqualTo(GameStatus.GAME_OVER)
    }
}
```

```kotlin
// Example: InputResponseTest.kt
@HiltAndroidTest
class InputResponseTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var inputHandler: InputHandler

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun `should register and respond to touch input`() {
        val inputEvent = TouchInputEvent(
            x = 150f,
            y = 250f,
            action = TouchAction.DOWN
        )

        val response = inputHandler.handleInput(inputEvent)

        assertThat(response.type).isEqualTo(InputResponseType.PLAYER_MOVE)
        assertThat(response.targetPosition).isEqualTo(Vector2(150f, 250f))
    }

    @Test
    fun `should debounce rapid consecutive inputs`() {
        val events = (1..10).map {
            TouchInputEvent(
                x = it * 10f,
                y = 100f,
                action = TouchAction.MOVE
            )
        }

        val responses = events.map { inputHandler.handleInput(it) }

        // Should debounce to fewer than 10 responses
        assertThat(responses.size).isLessThan(10)
    }
}
```

---

## CI/CD Pipeline

**Purpose**: Automated testing, coverage reporting, and quality checks.

**Technology:**
- **GitHub Actions** - CI/CD automation ([End-to-End Guide](https://dev.to/devcloudninjas/end-to-end-cicd-pipeline-using-github-actions-for-android-application-36i5))
- **JaCoCo** - Code coverage reporting ([Medium Guide](https://medium.com/@jiusonggao/android-test-coverage-report-with-github-actions-ci-2ce9d2ef9c4f))
- **Detekt** - Kotlin static analysis
- **KtLint** - Code formatting
- **GitHub Artifacts** - Test report storage

### Workflow Configuration

```yaml
# .github/workflows/test-coverage.yml
name: Test & Coverage

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main, develop]

jobs:
  test:
    name: Unit Tests + Coverage
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
          cache: gradle

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Run unit tests with coverage
        run: ./gradlew test jacocoTestReport --stacktrace

      - name: Verify coverage thresholds
        run: ./gradlew jacocoTestCoverageVerification

      - name: Upload coverage to Codecov
        uses: codecov/codecov-action@v4
        with:
          files: ./app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml
          flags: unittests
          name: codecov-umbrella

      - name: Publish test report
        uses: dorny/test-reporter@v1
        if: always()
        with:
          name: Unit Tests
          path: '**/build/test-results/test/**/TEST-*.xml'
          reporter: java-junit
          fail-on-error: true

      - name: Upload JaCoCo report
        uses: actions/upload-artifact@v4
        with:
          name: jacoco-report
          path: app/build/reports/jacoco/

  android-test:
    name: Android Instrumented Tests
    runs-on: macos-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
          cache: gradle

      - name: Run Android instrumented tests
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 33
          target: google_apis
          arch: x86_64
          script: ./gradlew connectedAndroidTest --stacktrace

      - name: Publish Android test report
        uses: dorny/test-reporter@v1
        if: always()
        with:
          name: Android Tests
          path: '**/build/reports/androidTests/**/TEST-*.xml'
          reporter: java-junit
          fail-on-error: true

  lint:
    name: Code Quality
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
          cache: gradle

      - name: Run Detekt
        run: ./gradlew detekt

      - name: Run KtLint
        run: ./gradlew ktlintCheck

      - name: Upload Detekt report
        uses: github/codeql-action/upload-sarif@v3
        if: always()
        with:
          sarif_file: app/build/reports/detekt/detekt.sarif
```

### Coverage Thresholds

```kotlin
// app/build.gradle.kts

jacoco {
    toolVersion = "0.8.11"
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    val fileFilter = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        "android/**/*.*",
        "**/di/**/*.*" // Generated DI code
    )

    val debugTree = fileTree("${buildDir}/tmp/kotlin-classes/debug") {
        exclude(fileFilter)
    }

    val mainSrc = "${project.projectDir}/src/main/java"

    sourceDirectories.setFrom(files(mainSrc))
    classDirectories.setFrom(files(debugTree))
    executionData.setFrom(fileTree(buildDir) {
        include("jacoco/testDebugUnitTest.exec")
    })
}

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("jacocoTestReport")

    violationRules {
        rule {
            limit {
                // Domain layer: 95% minimum
                element = "CLASS"
                includes = listOf("com.simplegame.domain.**")

                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.95".toBigDecimal()
            }
        }

        rule {
            limit {
                // Data layer: 80% minimum
                element = "CLASS"
                includes = listOf("com.simplegame.data.**")

                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }

        rule {
            limit {
                // Presentation layer ViewModels: 85% minimum
                element = "CLASS"
                includes = listOf("com.simplegame.presentation.**.**ViewModel*")

                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.85".toBigDecimal()
            }
        }

        rule {
            limit {
                // Overall: 80% minimum
                element = "BUNDLE"

                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}
```

---

## Key Dependencies

### Core Gradle Dependencies

```kotlin
// build.gradle.kts (Project level)

buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.5.2")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.0")
        classpath("com.google.dagger:hilt-android-gradle-plugin:2.52")
        classpath("org.jacoco:org.jacoco.core:0.8.11")
    }
}

plugins {
    id("com.diffplug.spotless") version "6.25.0" apply false
    id("io.gitlab.arturbosch.detekt") version "1.23.6" apply false
}
```

```kotlin
// app/build.gradle.kts (App level)

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("kotlin-kapt")
    id("jacoco")
    id("io.gitlab.arturbosch.detekt")
    id("com.diffplug.spotless")
}

android {
    namespace = "com.simplegame"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.simplegame"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }

        // Enable coverage
        enableUnitTestCoverage = true
        enableAndroidTestCoverage = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.3")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.52")
    kapt("com.google.dagger:hilt-android-compiler:2.52")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Testing - Unit
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testImplementation("org.jetbrains.kotlin:kotlin-test:2.1.0")
    testImplementation("io.mockk:mockk:1.13.12")
    testImplementation("app.cash.turbine:turbine:1.1.0")
    testImplementation("com.willowtreeapps.assertk:assertk:0.28.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.arch.core:core-testing:2.2.0")

    // Testing - Instrumented
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.7.5")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.7.5")

    // Hilt Testing
    testImplementation("com.google.dagger:hilt-android-testing:2.52")
    kaptTest("com.google.dagger:hilt-android-compiler:2.52")
    androidTestImplementation("com.google.dagger:hilt-android-testing:2.52")
    kaptAndroidTest("com.google.dagger:hilt-android-compiler:2.52")

    // Room Testing
    testImplementation("androidx.room:room-testing:2.6.1")

    // Detekt
    detektPlugins("io.gitlab.arturbosch.detekt:detekt-formatting:1.23.6")
}

// Detekt configuration
detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom("$projectDir/config/detekt/detekt.yml")
    baseline = file("$projectDir/config/detekt/baseline.xml")
}

// Spotless configuration
spotless {
    kotlin {
        target("**/*.kt")
        ktlint()
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint()
    }
}

// Test tasks
tasks.withType<Test> {
    useJUnitPlatform()

    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = false
    }

    // System properties for tests
    systemProperty("junit.jupiter.execution.parallel.enabled", "true")
    systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    systemProperty("junit.jupiter.execution.parallel.mode.classes.default", "concurrent")
}
```

---

## Sample Module Breakdown

### Domain Layer (What to Test Where)

**`domain/model/`** - Pure data classes with business logic
```kotlin
// GameState.kt
@Immutable
data class GameState(
    val score: Int = 0,
    val level: Int = 1,
    val playerPosition: Vector2 = Vector2.Zero,
    val enemies: List<Enemy> = emptyList(),
    val powerUps: List<PowerUp> = emptyList(),
    val status: GameStatus = GameStatus.ACTIVE,
    val lives: Int = 3
) {
    companion object {
        fun initial() = GameState()
    }

    val isGameOver: Boolean
        get() = lives <= 0

    val isWinConditionMet: Boolean
        get() = score >= WIN_THRESHOLD && status == GameStatus.ACTIVE

    fun addScore(points: Int): GameState {
        require(points >= 0) { "Points cannot be negative" }
        return copy(score = score + points)
    }

    fun loseLife(): GameState {
        return copy(lives = lives - 1)
    }

    fun withPlayerPosition(position: Vector2): GameState {
        return copy(playerPosition = position)
    }
}
```

**Test:**
```kotlin
// GameStateTest.kt
class GameStateTest {
    @Test
    fun `isGameOver should return true when lives is zero`() {
        val state = GameState(lives = 0)
        assertThat(state.isGameOver).isTrue()
    }

    @Test
    fun `addScore should throw on negative points`() {
        val state = GameState.initial()
        assertThat {
            state.addScore(-10)
        }.isInstanceOf<IllegalArgumentException>()
    }
}
```

**`domain/usecase/`** - Business logic orchestration
```kotlin
// ProcessInputUseCase.kt
class ProcessInputUseCase(
    private val gameRepository: GameRepository,
    private val physicsEngine: PhysicsEngine
) {
    suspend operator fun invoke(
        state: GameState,
        input: TouchInputEvent
    ): Result<GameState> = withContext(Dispatchers.Default) {
        when (input.action) {
            TouchAction.DOWN -> handleTap(state, input)
            TouchAction.MOVE -> handleMove(state, input)
            TouchAction.UP -> handleRelease(state, input)
        }
    }

    private fun handleTap(state: GameState, input: TouchInputEvent): Result<GameState> {
        // Validate input
        if (!isValidInput(input)) {
            return Result.failure(InvalidInputException("Invalid tap coordinates"))
        }

        // Calculate new position
        val targetPosition = Vector2(input.x, input.y)
        val updatedState = state.withPlayerPosition(targetPosition)

        return Result.success(updatedState)
    }

    // ... other handlers
}
```

**Test:**
```kotlin
// ProcessInputUseCaseTest.kt
class ProcessInputUseCaseTest {
    private lateinit var useCase: ProcessInputUseCase
    private lateinit var fakeRepository: FakeGameRepository
    private lateinit var fakePhysicsEngine: FakePhysicsEngine

    @BeforeEach
    fun setup() {
        fakeRepository = FakeGameRepository()
        fakePhysicsEngine = FakePhysicsEngine()
        useCase = ProcessInputUseCase(fakeRepository, fakePhysicsEngine)
    }

    @Test
    fun `should update player position on tap`() = runTest {
        val initialState = GameState.initial()
        val input = TouchInputEvent(x = 100f, y = 200f, action = TouchAction.DOWN)

        val result = useCase(initialState, input)

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.playerPosition).isEqualTo(Vector2(100f, 200f))
    }

    @Test
    fun `should return failure on invalid input`() = runTest {
        val initialState = GameState.initial()
        val input = TouchInputEvent(x = -100f, y = -200f, action = TouchAction.DOWN)

        val result = useCase(initialState, input)

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf<InvalidInputException>()
    }
}
```

**`domain/service/`** - Core game systems
```kotlin
// PhysicsEngine.kt
class PhysicsEngine(
    private val gravity: Vector2 = Vector2(0f, 9.8f),
    private val friction: Float = 0.95f
) {
    fun update(
        entity: GameObject,
        others: List<GameObject>,
        deltaTime: Float
    ): GameObject {
        // Apply gravity
        val newVelocity = entity.velocity + (gravity * deltaTime)

        // Apply friction
        val finalVelocity = newVelocity * friction

        // Update position
        val newPosition = entity.position + (finalVelocity * deltaTime)

        // Check collisions
        val (collided, resolvedVelocity) = checkAndResolveCollisions(
            entity.copy(position = newPosition, velocity = finalVelocity),
            others
        )

        return entity.copy(
            position = if (collided) entity.position else newPosition,
            velocity = resolvedVelocity
        )
    }

    private fun checkAndResolveCollisions(
        entity: GameObject,
        others: List<GameObject>
    ): CollisionResult {
        // Collision detection logic
        for (other in others) {
            if (entity.bounds.intersects(other.bounds)) {
                return CollisionResult(
                    collided = true,
                    resolvedVelocity = resolveCollision(entity, other)
                )
            }
        }
        return CollisionResult(collided = false, resolvedVelocity = entity.velocity)
    }
}
```

**Test:**
```kotlin
// PhysicsEngineTest.kt
class PhysicsEngineTest {
    private lateinit var physicsEngine: PhysicsEngine

    @BeforeEach
    fun setup() {
        physicsEngine = PhysicsEngine()
    }

    @Test
    fun `should apply gravity to falling object`() {
        val ball = GameObject(
            position = Vector2(0f, 0f),
            velocity = Vector2(0f, 0f)
        )

        val updated = physicsEngine.update(ball, emptyList(), deltaTime = 1.0f)

        assertThat(updated.velocity.y).isGreaterThan(0f)
        assertThat(updated.position.y).isGreaterThan(0f)
    }

    @Test
    fun `should detect and resolve collision`() {
        val object1 = GameObject(
            position = Vector2(0f, 0f),
            bounds = Bounds(50f, 50f),
            velocity = Vector2(10f, 0f)
        )

        val object2 = GameObject(
            position = Vector2(60f, 0f),
            bounds = Bounds(50f, 50f),
            velocity = Vector2(0f, 0f)
        )

        val result = physicsEngine.update(object1, listOf(object2), deltaTime = 0.1f)

        // Should have bounced back
        assertThat(result.velocity.x).isLessThan(10f)
    }
}
```

### Data Layer (What to Test Where)

**`data/repository/`** - Data access implementations
```kotlin
// GameRepositoryImpl.kt
class GameRepositoryImpl(
    private val gameStateDao: GameStateDao,
    private val scoreDao: ScoreDao,
    private val dataStore: DataStore<Preferences>
) : GameRepository {

    override suspend fun saveGameState(state: GameState) {
        gameStateDao.insert(state.toEntity())
    }

    override suspend fun getGameState(): GameState? {
        return gameStateDao.getLatest()?.toDomain()
    }

    override suspend fun getHighScores(limit: Int): List<Score> {
        return scoreDao.getTopScores(limit).map { it.toDomain() }
    }
}
```

**Test:**
```kotlin
// GameRepositoryImplTest.kt
class GameRepositoryImplTest {
    private lateinit var repository: GameRepositoryImpl
    private lateinit var fakeGameStateDao: FakeGameStateDao
    private lateinit var fakeScoreDao: FakeScoreDao
    private lateinit var fakeDataStore: FakeDataStore

    @BeforeEach
    fun setup() {
        fakeGameStateDao = FakeGameStateDao()
        fakeScoreDao = FakeScoreDao()
        fakeDataStore = FakeDataStore()
        repository = GameRepositoryImpl(
            fakeGameStateDao,
            fakeScoreDao,
            fakeDataStore
        )
    }

    @Test
    fun `should save and retrieve game state`() = runTest {
        val originalState = GameState(
            score = 1500,
            level = 5,
            playerPosition = Vector2(100f, 200f)
        )

        repository.saveGameState(originalState)
        val retrieved = repository.getGameState()

        assertThat(retrieved).isNotNull()
        assertThat(retrieved!!.score).isEqualTo(1500)
        assertThat(retrieved.level).isEqualTo(5)
        assertThat(retrieved.playerPosition).isEqualTo(Vector2(100f, 200f))
    }
}
```

### Presentation Layer (What to Test Where)

**`presentation/game/GameViewModel.kt`** - UI state management
```kotlin
@HiltViewModel
class GameViewModel @Inject constructor(
    private val initializeGameUseCase: InitializeGameUseCase,
    private val updateGameStateUseCase: UpdateGameStateUseCase,
    private val processInputUseCase: ProcessInputUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<GameContract.State>(GameContract.State.Loading)
    val state: StateFlow<GameContract.State> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<GameContract.Effect>()
    val effect: SharedFlow<GameContract.Effect> = _effect.asSharedFlow()

    init {
        onIntent(GameContract.Intent.Initialize)
    }

    fun onIntent(intent: GameContract.Intent) {
        viewModelScope.launch {
            when (intent) {
                is GameContract.Intent.Initialize -> initializeGame()
                is GameContract.Intent.PlayerMove -> handlePlayerMove(intent.x, intent.y)
                is GameContract.Intent.PauseGame -> pauseGame()
                is GameContract.Intent.ResumeGame -> resumeGame()
            }
        }
    }

    private suspend fun initializeGame() {
        _state.value = GameContract.State.Loading

        initializeGameUseCase()
            .onSuccess { gameState ->
                _state.value = GameContract.State.Playing(
                    score = gameState.score,
                    level = gameState.level,
                    playerPosition = gameState.playerPosition
                )
            }
            .onFailure { error ->
                _state.value = GameContract.State.Error(error.message ?: "Unknown error")
            }
    }

    private suspend fun handlePlayerMove(x: Float, y: Float) {
        val currentState = _state.value
        if (currentState !is GameContract.State.Playing) return

        processInputUseCase(
            state = currentState.toDomain(),
            input = TouchInputEvent(x, y, TouchAction.DOWN)
        ).onSuccess { updatedState ->
            _state.value = currentState.copy(
                playerPosition = updatedState.playerPosition
            )
        }
    }
}
```

**Test:**
```kotlin
// GameViewModelTest.kt
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private lateinit var viewModel: GameViewModel
    private lateinit var fakeInitializeUseCase: FakeInitializeGameUseCase
    private lateinit var fakeUpdateUseCase: FakeUpdateGameStateUseCase
    private lateinit var fakeProcessInputUseCase: FakeProcessInputUseCase
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeInitializeUseCase = FakeInitializeGameUseCase()
        fakeUpdateUseCase = FakeUpdateGameStateUseCase()
        fakeProcessInputUseCase = FakeProcessInputUseCase()

        viewModel = GameViewModel(
            initializeGameUseCase = fakeInitializeUseCase,
            updateGameStateUseCase = fakeUpdateUseCase,
            processInputUseCase = fakeProcessInputUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should initialize game on creation`() = runTest {
        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state).isInstanceOf(GameContract.State.Playing::class.java)
    }

    @Test
    fun `should handle player move`() = runTest {
        // Initialize first
        fakeInitializeUseCase.setResult(GameState.initial())
        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        // Send move intent
        fakeProcessInputUseCase.setResult(GameState.initial().copy(playerPosition = Vector2(100f, 200f)))
        viewModel.onIntent(GameContract.Intent.PlayerMove(100f, 200f))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value as GameContract.State.Playing
        assertThat(state.playerPosition).isEqualTo(Vector2(100f, 200f))
    }
}
```

---

## Summary

This architecture provides:

1. **Testability First**: Domain layer has zero Android dependencies, enabling pure unit tests at 100% coverage
2. **Clear Boundaries**: Each layer has distinct testing responsibilities
3. **Modern Stack**: Jetpack Compose + Kotlin + Coroutines + Flow for reactive, declarative UI
4. **Comprehensive Testing**: Unit, UI, Integration, E2E, and Gameplay tests cover all aspects
5. **Automated Quality**: CI/CD pipeline enforces coverage thresholds and code quality
6. **Maintainability**: Small, focused modules with high cohesion and low coupling

**Key Sources:**
- [Android Developers - Compose Testing](https://developer.android.com/develop/ui/compose/testing)
- [Kotlin Multiplatform Testing Guide 2025](https://www.kmpship.app/blog/kotlin-multiplatform-testing-guide-2025)
- [Complete Android Testing Strategies](https://medium.com/codetodeploy/the-complete-guide-to-android-testing-strategies-building-bulletproof-apps-98d42375cd49)
- [Mobile Game Testing Checklist](https://qawerk.com/blog/mobile-game-testing-detailed-qa-checklist/)
- [Android Test Coverage with GitHub Actions](https://medium.com/@jiusonggao/android-test-coverage-report-with-github-actions-ci-2ce9d2ef9c4f)
- [Unit Testing ViewModels in Android](https://medium.com/@chetanshingare2991/a-complete-guide-to-unit-testing-viewmodels-in-android-using-mockk-a80806d69a81)
- [The Guide to Mobile Game Testing](https://sandra-parker.medium.com/the-guide-to-mobile-game-testing-types-techniques-challenges-and-more-a01ddf30027a)

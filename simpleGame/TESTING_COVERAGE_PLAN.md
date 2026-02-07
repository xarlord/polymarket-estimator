# Testing Coverage Plan - Implementation Guide

**Project**: Simple yet engaging Android game
**Target**: 100% test coverage (with realistic layer targets)
**Last Updated**: 2026-02-06

---

## Coverage Targets by Layer

Based on industry best practices ([Kodeco TDD](https://www.kodeco.com/books/android-test-driven-development-by-tutorials/v2.0/chapters/2-what-is-a-test), [ProAndroidDev](https://proandroiddev.com/app-architecture-junit-tests-ec416827f071)):

| Layer | Coverage Target | Test Type | Rationale |
|-------|----------------|-----------|-----------|
| **Domain** | **95-100%** | Pure Unit Tests | No Android dependencies, pure business logic |
| **Data (Repositories)** | **80-90%** | Unit + Integration | Moderate dependencies, testable with fakes |
| **Data (DataSources)** | **70-80%** | Integration Tests | Room/Network dependencies |
| **Presentation (ViewModels)** | **85-95%** | Unit Tests | Testable with use case fakes |
| **Presentation (UI)** | **60-70%** | Compose UI Tests | Focus on critical paths, not pixel-perfect |
| **E2E Flows** | **Critical paths only** | Instrumented Tests | New player, game session, pause/resume |

---

## Test Pyramid

```
                    /\
                   /  \
                  / E2E\           5% (Critical user flows)
                 /------\
                /        \
               / Gameplay \       5% (Game mechanics verification)
              /----------\
             /            \
            /Integration  \      10% (Cross-layer tests)
           /--------------\
          /                \
         /     UI Tests     \    20% (Compose UI testing)
        /--------------------\
       /                      \
      /      Unit Tests        \  60% (Business logic)
     /--------------------------\
```

---

## Layer-by-Layer Testing Guide

### 1. Domain Layer (95-100% coverage)

**Location**: `app/src/test/java/com/simplegame/domain/`

**What to Test:**
- All `model/` classes (immutable data classes with logic)
- All `usecase/` classes (business logic orchestration)
- All `service/` classes (game engines, physics, collision)

**Example Test Structure:**

```kotlin
// domain/usecase/CalculateScoreUseCaseTest.kt
class CalculateScoreUseCaseTest {
    private lateinit var useCase: CalculateScoreUseCase

    @BeforeEach
    fun setup() {
        useCase = CalculateScoreUseCase()
    }

    @Test
    fun `should calculate base score correctly`() {
        val input = ScoreInput(basePoints = 100, multiplier = 1.0, timeBonus = 0)
        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(100)
    }

    @Test
    fun `should apply combo multiplier correctly`() {
        val input = ScoreInput(basePoints = 100, multiplier = 2.5, timeBonus = 0)
        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(250)
    }

    @Test
    fun `should add time bonus correctly`() {
        val input = ScoreInput(basePoints = 100, multiplier = 1.0, timeBonus = 50)
        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(150)
    }

    @Test
    fun `should handle zero points`() {
        val input = ScoreInput(basePoints = 0, multiplier = 1.0, timeBonus = 0)
        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(0)
    }

    @Test
    fun `should round fractional scores`() {
        val input = ScoreInput(basePoints = 100, multiplier = 1.33, timeBonus = 0)
        val result = useCase(input)

        assertThat(result.totalScore).isEqualTo(133)
    }
}
```

**Coverage Verification:**
```bash
./gradlew testDebugUnitTest --tests "com.simplegame.domain.*"
./gradlew jacocoTestReport
# Check: app/build/reports/jacoco/jacocoTestReport/html/index.html
# Target: 95-100% for com.simplegame.domain package
```

---

### 2. Data Layer - Repositories (80-90% coverage)

**Location**: `app/src/test/java/com/simplegame/data/repository/`

**What to Test:**
- CRUD operations
- Data transformation (Entity ↔ Domain)
- Error handling
- Caching logic

**Example Test Structure:**

```kotlin
// data/repository/GameRepositoryImplTest.kt
class GameRepositoryImplTest {
    private lateinit var repository: GameRepositoryImpl
    private lateinit var fakeGameStateDao: FakeGameStateDao
    private lateinit var fakeScoreDao: FakeScoreDao

    @BeforeEach
    fun setup() {
        fakeGameStateDao = FakeGameStateDao()
        fakeScoreDao = FakeScoreDao()
        repository = GameRepositoryImpl(fakeGameStateDao, fakeScoreDao)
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
    }

    @Test
    fun `should return null when no state exists`() = runTest {
        val retrieved = repository.getGameState()

        assertThat(retrieved).isNull()
    }

    @Test
    fun `should save multiple scores and retrieve top 10`() = runTest {
        val scores = (1..20).map { Score(it * 100, "Player$it", Date()) }
        scores.forEach { repository.saveScore(it) }

        val topScores = repository.getHighScores(10)

        assertThat(topScores).hasSize(10)
        assertThat(topScores.first().points).isEqualTo(2000)
    }

    @Test
    fun `should overwrite existing game state on save`() = runTest {
        repository.saveGameState(GameState(score = 100))
        repository.saveGameState(GameState(score = 200))

        val retrieved = repository.getGameState()

        assertThat(retrieved!!.score).isEqualTo(200)
    }
}
```

---

### 3. Data Layer - DataSources (70-80% coverage)

**Location**: `app/src/test/java/com/simplegame/data/datasource/local/`

**What to Test:**
- Room DAO operations
- DataStore preferences
- Error handling

**Example Test Structure:**

```kotlin
// data/datasource/local/GameStateDaoTest.kt
@RunWith(AndroidJUnit4::class)
class GameStateDaoTest {
    private lateinit var database: GameDatabase
    private lateinit var dao: GameStateDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().context,
            GameDatabase::class.java
        ).build()
        dao = database.gameStateDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `should insert and retrieve game state`() = runTest {
        val entity = GameStateEntity(
            id = 1,
            score = 1500,
            level = 5,
            playerX = 100f,
            playerY = 200f,
            status = "PAUSED",
            timestamp = System.currentTimeMillis()
        )

        dao.insert(entity)
        val retrieved = dao.getLatest()

        assertThat(retrieved).isNotNull()
        assertThat(retrieved!!.score).isEqualTo(1500)
        assertThat(retrieved.level).isEqualTo(5)
    }

    @Test
    fun `should replace existing state on insert`() = runTest {
        val entity1 = GameStateEntity(id = 1, score = 100, level = 1, playerX = 0f, playerY = 0f, status = "ACTIVE", timestamp = 1)
        val entity2 = GameStateEntity(id = 1, score = 200, level = 2, playerX = 10f, playerY = 10f, status = "ACTIVE", timestamp = 2)

        dao.insert(entity1)
        dao.insert(entity2)

        val all = dao.getAll()

        assertThat(all).hasSize(1)
        assertThat(all[0].score).isEqualTo(200)
    }
}
```

---

### 4. Presentation Layer - ViewModels (85-95% coverage)

**Location**: `app/src/test/java/com/simplegame/presentation/`

**What to Test:**
- State transitions
- Intent handling
- Effect emission
- Error handling

**Example Test Structure:**

```kotlin
// presentation/game/GameViewModelTest.kt
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private lateinit var viewModel: GameViewModel
    private lateinit var fakeUseCases: FakeUseCases
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeUseCases = FakeUseCases()
        viewModel = GameViewModel(fakeUseCases)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Loading`() {
        val state = viewModel.state.value

        assertThat(state).isInstanceOf(GameContract.State.Loading::class.java)
    }

    @Test
    fun `on Initialize intent should emit Playing state`() = runTest {
        fakeUseCases.initializeGameUseCase.setResult(GameState.initial())

        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state).isInstanceOf(GameContract.State.Playing::class.java)
    }

    @Test
    fun `on Initialize intent should emit Error when use case fails`() = runTest {
        fakeUseCases.initializeGameUseCase.setResult(Result.failure(RuntimeException("Failed")))

        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state).isInstanceOf(GameContract.State.Error::class.java)
        assertThat((state as GameContract.State.Error).message).isEqualTo("Failed")
    }

    @Test
    fun `on PlayerMove intent should update player position`() = runTest {
        // Setup
        fakeUseCases.initializeGameUseCase.setResult(GameState.initial())
        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        // Test
        fakeUseCases.processInputUseCase.setResult(
            GameState.initial().copy(playerPosition = Vector2(100f, 200f))
        )
        viewModel.onIntent(GameContract.Intent.PlayerMove(100f, 200f))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value as GameContract.State.Playing
        assertThat(state.playerPosition).isEqualTo(Vector2(100f, 200f))
    }

    @Test
    fun `should emit NavigateTo effect on game over`() = runTest {
        fakeUseCases.initializeGameUseCase.setResult(
            GameState.initial().copy(status = GameStatus.GAME_OVER)
        )

        viewModel.onIntent(GameContract.Intent.Initialize)
        testDispatcher.scheduler.advanceUntilIdle()

        val effects = mutableListOf<GameContract.Effect>()
        val job = launch {
            viewModel.effect.collect { effects.add(it) }
        }

        testDispatcher.scheduler.advanceUntilIdle()
        job.cancel()

        assertThat(effects).contains(GameContract.Effect.NavigateToGameOver)
    }
}
```

---

### 5. Presentation Layer - UI Tests (60-70% coverage)

**Location**: `app/src/androidTest/java/com/simplegame/presentation/`

**What to Test:**
- Critical UI components
- User interactions
- Navigation flows
- Accessibility

**Example Test Structure:**

```kotlin
// presentation/game/GameScreenTest.kt
class GameScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `should display loading state initially`() {
        val viewModel = GameViewModel(FakeUseCases().apply {
            initializeGameUseCase.setResult(GameState.initial())
        })

        composeTestRule.setContent {
            SimpleGameTheme {
                GameScreen(viewModel = viewModel)
            }
        }

        composeTestRule
            .onNodeWithText("Loading...")
            .assertIsDisplayed()
    }

    @Test
    fun `should display game canvas in playing state`() {
        val viewModel = GameViewModel(FakeUseCases().apply {
            initializeGameUseCase.setResult(GameState.initial())
        })

        composeTestRule.setContent {
            SimpleGameTheme {
                GameScreen(viewModel = viewModel)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.state.value is GameContract.State.Playing
        }

        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("ScoreDisplay")
            .assertIsDisplayed()
    }

    @Test
    fun `pause button should be clickable`() {
        val viewModel = GameViewModel(FakeUseCases().apply {
            initializeGameUseCase.setResult(GameState.initial())
        })

        composeTestRule.setContent {
            SimpleGameTheme {
                GameScreen(viewModel = viewModel)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.state.value is GameContract.State.Playing
        }

        composeTestRule
            .onNodeWithContentDescription("Pause Game")
            .performClick()

        // Verify pause intent was sent
        composeTestRule
            .onNodeWithText("Resume")
            .assertIsDisplayed()
    }

    @Test
    fun `tap on canvas should trigger player move`() {
        val viewModel = GameViewModel(FakeUseCases().apply {
            initializeGameUseCase.setResult(GameState.initial())
            processInputUseCase.setResult(GameState.initial().copy(playerPosition = Vector2(100f, 200f)))
        })

        composeTestRule.setContent {
            SimpleGameTheme {
                GameScreen(viewModel = viewModel)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            viewModel.state.value is GameContract.State.Playing
        }

        composeTestRule
            .onNodeWithTag("GameCanvas")
            .performTouchInput {
                click(Offset(100f, 200f))
            }

        testScheduler.advanceUntilIdle()

        val state = viewModel.state.value as GameContract.State.Playing
        assertThat(state.playerPosition).isEqualTo(Vector2(100f, 200f))
    }
}
```

---

### 6. Integration Tests (10% of total tests)

**Location**: `app/src/androidTest/java/com/simplegame/integration/`

**What to Test:**
- Repository + Room integration
- Use case + Repository integration
- ViewModel + Use case integration

**Example Test Structure:**

```kotlin
// integration/ScoringIntegrationTest.kt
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

---

### 7. E2E Tests (Critical paths only)

**Location**: `app/src/androidTest/java/com/simplegame/e2e/`

**What to Test:**
- New player onboarding flow
- Complete game session
- Pause/resume functionality

**Example Test Structure:**

```kotlin
// e2e/NewPlayerFlowTest.kt
@HiltAndroidTest
class NewPlayerFlowTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    @Before
    fun setup() {
        hiltRule.inject()
        runBlocking { gameRepository.clearAllData() }
    }

    @Test
    fun `new player should complete first game session`() {
        // 1. Launch app - Should see main menu
        composeTestRule
            .onNodeWithText("Play")
            .assertIsDisplayed()

        // 2. Tap Play - Should see game screen
        composeTestRule
            .onNodeWithText("Play")
            .performClick()

        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()

        // 3. Make some moves - Score should increase
        composeTestRule.onNodeWithTag("GameCanvas")
            .performTouchInput { click(Offset(100f, 200f)) }

        composeTestRule
            .onNodeWithTag("ScoreDisplay")
            .assertExists()

        // 4. Pause game - Should see pause menu
        composeTestRule
            .onNodeWithContentDescription("Pause Game")
            .performClick()

        composeTestRule
            .onNodeWithText("Resume")
            .assertIsDisplayed()

        // 5. Resume - Game state preserved
        composeTestRule
            .onNodeWithText("Resume")
            .performClick()

        composeTestRule
            .onNodeWithTag("GameCanvas")
            .assertIsDisplayed()
    }
}
```

---

### 8. Gameplay Tests (5% of total tests)

**Location:** `app/src/androidTest/java/com/simplegame/gameplay/`

**What to Test:**
- Game loop timing
- Physics simulation
- State transitions
- Input response

**Example Test Structure:**

```kotlin
// gameplay/PhysicsSimulationTest.kt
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
            restitution = 0.8f,
            mass = 1.0f
        )

        val ground = GameObject(
            position = Vector2(0f, 0f),
            bounds = Bounds(1000f, 10f),
            isStatic = true
        )

        var currentState = ball
        repeat(10) { step ->
            currentState = physicsEngine.update(
                currentState,
                listOf(ground),
                deltaTime = 0.016f
            )

            if (step == 0) {
                assertThat(currentState.velocity.y).isGreaterThan(0f)
            }
        }

        // Should have bounced
        assertThat(currentState.velocity.y).isLessThan(0f)
    }
}
```

---

## Test Execution Order

### Local Development
```bash
# 1. Fast feedback during development
./gradlew testDebugUnitTest --continuous

# 2. Full unit test suite
./gradlew testDebugUnitTest

# 3. Check coverage
./gradlew jacocoTestReport
open app/build/reports/jacoco/jacocoTestReport/html/index.html

# 4. Run instrumented tests (when needed)
./gradlew connectedAndroidTest
```

### Pre-Commit
```bash
# Quick checks (run by git pre-commit hook)
./gradlew testDebugUnitTest
./gradlew detekt
./gradlew ktlintCheck
```

### CI/CD Pipeline
```bash
# Full test suite with coverage
./gradlew test jacocoTestReport jacocoTestCoverageVerification

# Instrumented tests
./gradlew connectedAndroidTest

# Lint checks
./gradlew detekt ktlintCheck
```

---

## Coverage Verification Commands

### Generate Coverage Report
```bash
./gradlew jacocoTestReport
```

### Verify Coverage Thresholds
```bash
./gradlew jacocoTestCoverageVerification
```

### View HTML Report
```bash
# Linux/Mac
open app/build/reports/jacoco/jacocoTestReport/html/index.html

# Windows
start app/build/reports/jacoco/jacocoTestReport/html/index.html
```

### Coverage by Package
```bash
# Domain layer coverage
./gradlew jacocoTestReport
# Check: com.simplegame.domain → Target: 95-100%

# Data layer coverage
# Check: com.simplegame.data → Target: 80-90%

# Presentation layer coverage
# Check: com.simplegame.presentation → Target: 70-85%
```

---

## Test Utilities

### Fake Repository Pattern
```kotlin
// test/FakeGameRepository.kt
class FakeGameRepository : GameRepository {
    private val gameStates = mutableListOf<GameState>()
    private val scores = mutableListOf<Score>()

    override suspend fun saveGameState(state: GameState) {
        gameStates.add(state)
    }

    override suspend fun getGameState(): GameState? {
        return gameStates.lastOrNull()
    }

    override suspend fun getHighScores(limit: Int): List<Score> {
        return scores.sortedByDescending { it.points }.take(limit)
    }

    // Helper methods for testing
    fun clear() {
        gameStates.clear()
        scores.clear()
    }

    fun setState(state: GameState) {
        gameStates.add(state)
    }
}
```

### Flow Testing Utilities
```kotlin
// test/FlowTestUtils.kt
fun <T> StateFlow<T>.testIn(scope: CoroutineScope): Turbine<T> =
    testIn(scope = scope, timeout = 5.seconds)

suspend fun <T> StateFlow<T>.awaitState(
    predicate: (T) -> Boolean
): T {
    var result: T? = null
    val job = launch {
        stateIn(this).collect {
            if (predicate(it)) {
                result = it
                cancel()
            }
        }
    }
    job.join()
    return result!!
}
```

### Game Test Factory
```kotlin
// test/GameTestFactory.kt
object GameTestFactory {
    fun createGameState(
        score: Int = 0,
        level: Int = 1,
        playerPosition: Vector2 = Vector2.Zero,
        status: GameStatus = GameStatus.ACTIVE
    ) = GameState(score, level, playerPosition, status)

    fun createEnemy(
        position: Vector2 = Vector2.Zero,
        type: EnemyType = EnemyType.BASIC
    ) = Enemy(position, type)

    fun createPowerUp(
        position: Vector2 = Vector2.Zero,
        type: PowerUpType = PowerUpType.SPEED_BOOST
    ) = PowerUp(position, type)
}
```

---

## Summary

This testing plan provides:

1. **Realistic Targets**: 95-100% for domain, 80-90% for data, 70-85% for presentation
2. **Clear Structure**: Each layer has defined testing responsibilities
3. **Fast Feedback**: Unit tests run in seconds, not minutes
4. **Comprehensive Coverage**: Unit → Integration → UI → E2E → Gameplay
5. **Automated Verification**: CI/CD enforces coverage thresholds

**Key Principle**: Focus testing effort where it matters most - business logic in the domain layer. UI and E2E tests should cover critical paths only, not every possible state.

**Sources:**
- [Kodeco Android TDD Guide](https://www.kodeco.com/books/android-test-driven-development-by-tutorials/v2.0/chapters/2-what-is-a-test)
- [ProAndroidDev Architecture Testing](https://proandroiddev.com/app-architecture-junit-tests-ec416827f071)
- [Kotlin Multiplatform Testing 2025](https://www.kmpship.app/blog/kotlin-multiplatform-testing-guide-2025)
- [Mobile Game Testing Checklist](https://qawerk.com/blog/mobile-game-testing-detailed-qa-checklist/)
- [Android Test Coverage GitHub Actions](https://medium.com/@jiusonggao/android-test-coverage-report-with-github-actions-ci-2ce9d2ef9c4f)

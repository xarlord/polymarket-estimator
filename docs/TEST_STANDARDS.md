# Testing Standards for Gravity Well

**Version:** 1.0
**Last Updated:** 2026-02-08
**Test Framework:** JUnit 5, Compose UI Testing, MockK
**Target Coverage:** 95% minimum

---

## Table of Contents

1. [Testing Principles](#testing-principles)
2. [Test Types](#test-types)
3. [When to Write Unit vs Instrumented Tests](#when-to-write-unit-vs-instrumented-tests)
4. [Mock Usage Guidelines](#mock-usage-guidelines)
5. [Test Isolation Requirements](#test-isolation-requirements)
6. [Assertion Best Practices](#assertion-best-practices)
7. [Test Data Management](#test-data-management)
8. [Common Testing Patterns](#common-testing-patterns)

---

## Testing Principles

### 1. Test What Matters

**DO test:**
- Business logic and rules
- User interactions and flows
- Critical calculations (physics, scoring)
- State management
- Edge cases and error conditions
- Integration between layers

**DON'T test:**
- Framework code (Compose, AndroidX, etc.)
- Third-party libraries
- Trivial getters/setters
- Auto-generated code (BuildConfig, R classes)
- Formatting and style (handled by lint tools)

### 2. Tests Are Documentation

Tests should serve as living documentation of:
- System behavior
- Business rules
- Edge cases
- Integration points

Write tests that explain **what** and **why**, not just **how**.

### 3. Tests Must Be Reliable

**Every test should:**
- Pass consistently (100% pass rate)
- Be independent of other tests
- Complete in reasonable time (< 5 seconds)
- Clean up after itself

### 4. Tests Must Be Maintainable

**Write tests that are:**
- Easy to understand
- Easy to modify
- Easy to debug
- Well-organized

---

## Test Types

### Unit Tests

**Purpose:** Test individual components in isolation

**When to Use:**
- Testing business logic
- Testing use case logic
- Testing entity behavior
- Testing data transformations
- Testing state management
- Testing algorithms

**Location:** `simpleGame/app/src/test/`

**Examples:**
- Game physics calculations
- Score calculations
- State transitions
- Use case logic
- Repository data access
- ViewModel state management

**Speed Requirement:**
- Must complete in < 2 seconds per test
- Total suite must run in < 5 minutes

**Characteristics:**
- Fast
- Focused
- Isolated
- Deterministic

### Instrumented Tests (UI/Integration)

**Purpose:** Test UI components and end-to-end flows

**When to Use:**
- Testing UI interactions
- Testing screen navigation
- Testing complete user flows
- Testing integration with Android framework
- Testing database operations
- Testing file I/O

**Location:** `simpleGame/app/src/androidTest/`

**Examples:**
- Compose UI component rendering
- Screen navigation flows
- Button click interactions
- Database CRUD operations
- Preference/DataStore persistence

**Speed Requirement:**
- Can be slower (< 30 seconds per test is acceptable)
- Total suite should run in < 10 minutes

**Characteristics:**
- Realistic
- Integration-heavy
- Slower than unit tests
- Requires Android framework

### Integration Tests

**Purpose:** Test interactions between layers

**When to Use:**
- Testing Repository → Use Case integration
- Testing Use Case → ViewModel integration
- Testing complete user flows
- Testing data persistence across sessions
- Testing state synchronization

**Location:** Can be in `test/` or `androidTest/` depending on need

**Examples:**
- End-to-game flow
- High score save and load
- Stats accumulation over multiple games
- Settings persistence

**Characteristics:**
- Cross-layer
- Realistic scenarios
- Medium speed

---

## When to Write Unit vs Instrumented Tests

### Unit Tests

**Write unit tests for:**

✅ **Business Logic:**
- Game physics calculations
- Score/streak multipliers
- Sector transitions
- Combo calculations

✅ **Data Transformations:**
- Entity state changes
- Mapping between layers
- Data validation

✅ **State Management:**
- Game state transitions
- ViewModels
- Use case outputs

✅ **Algorithms:**
- Obstacle generation
- Collision detection logic
- Pattern generation

❌ **NOT for:**
- UI rendering (requires instrumented)
- Framework integrations (requires instrumented)
- File I/O (requires instrumented or special test setup)

### Instrumented Tests

**Write instrumented tests for:**

✅ **UI Components:**
- Screen rendering
- Button interactions
- Animations
- Layout validation

✅ **Android Framework:**
- Database operations
- SharedPreferences/DataStore
- File I/O
- Context-dependent operations

✅ **End-to-End Flows:**
- Complete user journeys
- Navigation flows
- Real device interactions

❌ **NOT for:**
- Pure business logic (use unit tests instead)
- Fast iteration tests (use unit tests instead)

### Decision Tree

```
Does the test need Android framework?
├── NO → Write unit test
└── YES → Does it need UI/Device?
    ├── NO → Write instrumented test (database, files, etc.)
    └── YES → Write UI component test
```

---

## Mock Usage Guidelines

### When to Mock

**DO mock:**
- External dependencies (repositories, services)
- Heavy dependencies (ViewModels, Use Cases in other tests)
- Network operations
- File system operations
- Time-sensitive operations

**DON'T mock:**
- Entities under test
- Value objects
- Simple data classes
- Utility functions
- Test data

### Mocking Best Practices

#### Use MockK for Kotlin

```kotlin
import io.mockk.*
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf

class GameViewModelTest {

    @Test
    fun testWithMock() = runTest {
        // Arrange
        val mockRepository = mockk<GameRepository>()
        val mockUseCase = mockk<GamePhysicsUseCase>()

        every { mockRepository.observeGameState() } returns flowOf(
            GameState(score = 100)
        )

        every { mockUseCase(any(), any(), any(), any()) } returns GameState(
            score = 200
        )

        // Act
        val viewModel = GameViewModel(
            repository = mockRepository,
            gamePhysicsUseCase = mockUseCase
        )

        // Assert
        assertEquals(200, viewModel.getGameState().score)

        coVerify { mockRepository.observeGameState() }
    }
}
```

#### Mock Verification

**DO verify:**
- Methods were called with correct parameters
- Interaction patterns
- State changes
- Number of invocations

```kotlin
// Verify exact calls
coVerify(exactly = 1) { repository.updateGameState(any()) }

// Verify at least once
coVerify(atLeast = 1) { repository.saveHighScore(any()) }

// Verify never called
coVerify(exactly = 0) { repository.deleteAllData() }

// Verify with specific parameters
coVerify { repository.saveHighScore(1000) }
```

#### Mock Partial Objects

**DON'T mock everything:**
```kotlin
// ❌ Bad - over-mocking
val mockGame = mockk<Game>()
every { mockGame.score } returns 100
every { mockGame.particle } returns Particle()
every { mockGame.gravityWells } returns persistentListOf()
```

**✅ Good - mock only dependencies:**
```kotlin
// ✅ Good - mock only repository
val mockRepository = mockk<GameRepository>()
every { mockRepository.observeGameState() } returns flowOf(
    GameState(score = 100) // Real entity
)
```

### Test Doubles vs Mocks

**Use Test Doubles (Fake objects) when:**
- You need a simple implementation
- Performance is critical
- Complex interactions required

```kotlin
// Fake repository for testing
class FakeGameRepository : GameRepository {
    private val gameState = MutableStateFlow(GameState())

    override fun observeGameState() = gameState.asStateFlow()
    override fun updateGameState(state: GameState) {
        gameState.value = state
    }
    // ... other methods with in-memory implementations
}
```

---

## Test Isolation Requirements

### Each Test Must:

#### 1. Create Its Own Data

```kotlin
@Test
fun testWithOwnData() = runTest {
    // Create fresh state for each test
    val gameState = GameState(
        score = 0,
        distance = 0f,
        status = GameStatus.PLAYING
    )

    // Test with this specific state
    val result = gamePhysics(gameState, 0.016f, 1080f, 2340f)

    // Assert
    assertTrue(result.score >= 0)
}
```

#### 2. Not Depend on Other Tests

```kotlin
// ❌ Bad - depends on test execution order
class TestSequence {
    @Test
    fun test1() {
        repository.updateGameState(GameState(score = 100))
    }

    @Test
    fun test2() {
        // This test will fail if test1 doesn't run first
        val state = repository.observeGameState().first()
        assertEquals(100, state.score)
    }
}

// ✅ Good - each test creates its own state
class IndependentTests {
    @Test
    fun test1() {
        repository.updateGameState(GameState(score = 100))
    }

    @Test
    fun test2() {
        repository.updateGameState(GameState(score = 0))
        val state = repository.observeGameState().first()
        assertEquals(0, state.score)
    }
}
```

#### 3. Clean Up Resources

```kotlin
@Test
fun testCleansUp() = runTest {
    val file = File.createTempFile("test", ".txt")

    try {
        // Perform test with file
        file.writeText("test data")

        // Verify
        assertEquals("test data", file.readText())
    } finally {
        // Always clean up
        file.delete()
    }
}
```

### Using @BeforeEach and @AfterEach

```kotlin
class IsolatedTest {

    private lateinit var repository: FakeGameRepository

    @BeforeEach
    fun setup() {
        // Create fresh state for each test
        repository = FakeGameRepository()
    }

    @Test
    fun test1() {
        // Use repository
    }

    @Test
    fun test2() {
        // Use fresh repository
        // Test is independent of test1
    }

    @AfterEach
    fun tearDown() {
        // Clean up resources if needed
        repository.close()
    }
}
```

---

## Assertion Best Practices

### Use Descriptive Assertions

```kotlin
// ❌ Bad - unclear assertion
assertNotNull(result)

// ✅ Good - descriptive assertion
assertEquals(expectedScore, result.score, "Score should match calculated value")
```

### Provide Context

```kotlin
// ✅ Good - includes message
assertTrue(
    gameState.score > 0,
    "Score should be positive after collecting well, got ${gameState.score}"
)
```

### Use Appropriate Assertions

```kotlin
// For equality
assertEquals(expected, actual)

// For booleans
assertTrue(condition, message)
assertFalse(condition, message)

// For nullability
assertNull(value, message)
assertNotNull(value, message)

// For collections
assertEquals(expectedList, actualList)
assertEquals(expectedSize, actualList.size)
```

### Avoid Over-Assertion

```kotlin
// ❌ Bad - over-asserting (tests implementation details)
@Test
fun testOverAsserted() {
    val viewModel = GameViewModel(repository, useCase)

    // Checking internal implementation
    assertEquals(State.RUNNING, viewModel.state) // Implementation detail

    // Should test behavior instead
    assertTrue(viewModel.isPlaying) // Behavior
}

// ✅ Good - tests behavior
@Test
fun testBehavior() {
    val viewModel = GameViewModel(repository, useCase)
    viewModel.startGame()

    assertTrue(viewModel.isPlaying, "Game should be playing after start")
}
```

---

## Test Data Management

### Use Test Factories

```kotlin
object TestDataFactory {

    fun createGameState(
        score: Int = 0,
        distance: Float = 0f,
        sector: Int = 1,
        status: GameStatus = GameStatus.PLAYING
    ) = GameState(
        score = score,
        distance = distance,
        sector = sector,
        status = status,
        particle = Particle(x = 540f, y = 1000f)
    )

    fun createGravityWell(
        id: String = "well1",
        x: Float = 540f,
        y: Float = 1000f,
        radius: Float = 100f
    ) = GravityWell(id, x, y, radius)
}
```

### Use Builders for Complex Objects

```kotlin
class GameStateBuilder {
    private var score: Int = 0
    private var distance: Float = 0f
    private var sector: Int = 1
    private var status: GameStatus = GameStatus.PLAYING

    fun withScore(score: Int) = apply { this.score = score }
    fun withDistance(distance: Float) = apply { this.distance = distance }
    fun withSector(sector: Int) = apply { this.sector = sector }
    fun withStatus(status: GameStatus) = apply { this.status = status }

    fun build() = GameState(
        score = score,
        distance = distance,
        sector = sector,
        status = status,
        particle = Particle()
    )
}

// Usage
val gameState = GameStateBuilder()
    .withScore(100)
    .withDistance(500f)
    .build()
```

### Test Data Constants

```kotlin
object TestConstants {
    // Screen
    const val SCREEN_WIDTH = 1080f
    const val SCREEN_HEIGHT = 2340f

    // Particle
    const val PARTICLE_START_X = 540f
    const val PARTICLE_START_Y = 1000f
    const val PARTICLE_RADIUS = 12f

    // Game
    const val INITIAL_SCORE = 0
    const val INITIAL_STREAK = 0
    const val INITIAL_SECTOR = 1

    // Timing
    const val DELTA_TIME_60FPS = 0.016f
    const val DELTA_TIME_30FPS = 0.033f

    // Collision
    const val COLLISION_DISTANCE = 40f

    // Scoring
    const val SCORE_PER_WELL = 10
    const val SCORE_PER_SECOND = 10
}
```

---

## Common Testing Patterns

### Pattern 1: Given-When-Then

```kotlin
@Test
fun `collecting well increases score`() = runTest {
    // Given
    val initialState = GameState(
        score = 100,
        gravityWells = persistentListOf(
            GravityWell("well1", 540f, 1000f, radius = 100f)
        )
    )

    // When
    val result = gamePhysics(
        initialState,
        deltaTime = 0.016f,
        screenWidth = 1080f,
        screenHeight = 2340f
    )

    // Then
    assertTrue(result.score > 100, "Score should increase after collecting well")
}
```

### Pattern 2: Table-Driven Tests

```kotlin
class ScoreCalculationTest {

    @ParameterizedTest
    @ValueSource(
        arguments = ArgumentSet.of(
            Arguments.of(0, 0, 0, "No collection"),
            Arguments.of(1, 10, 1, "Single well"),
            Arguments.of(3, 30, 1, "Multiple wells"),
            Arguments.of(5, 50, 1, "Many wells")
        )
    )
    fun `score calculates correctly`(
        baseScore: Int,
        wellCount: Int,
        multiplier: Int,
        description: String
    ) = runTest {
        val gameState = GameState(
            score = baseScore,
            streak = wellCount
        )

        val result = gameState.getComboMultiplier()

        assertEquals(multiplier.toFloat(), result)
    }
}
```

### Pattern 3: State Verification

```kotlin
@Test
fun `pause toggles game state`() = runTest {
    val repository = FakeGameRepository()
    val viewModel = GameViewModel(
        repository = repository,
        gamePhysicsUseCase = mockPhysicsUseCase,
        endGameUseCase = mockEndGameUseCase
    )

    // Initially not paused
    assertFalse(viewModel.uiState.value.isPaused)

    // Toggle pause
    viewModel.togglePause()

    // Now paused
    assertTrue(viewModel.uiState.value.isPaused)
}
```

### Pattern 4: Coroutine Testing

```kotlin
@Test
fun `state flow emits values correctly`() = runTest {
    val repository = FakeGameRepository()
    val stateFlow = repository.observeGameState()

    // Collect all values
    val values = mutableListOf<GameState>()
    val job = launch(UnconfinedTestDispatcher) {
        stateFlow.collect { values.add(it) }
    }

    // Perform actions
    repository.updateGameState(GameState(score = 100))
    repository.updateGameState(GameState(score = 200))

    // Wait for emissions
    delay(100)

    // Cancel and verify
    job.cancel()

    assertTrue(values.size >= 2, "Should emit at least 2 states")
    assertEquals(200, values.last().score)
}
```

---

## Test Quality Checklist

Before committing, verify each test:

### Test Completeness

- [ ] Has a clear, descriptive name
- [ ] Tests one specific thing
- [ ] Has Arrange-Act-Assert structure
- [ ] Tests both success and failure cases
- [ ] Includes assertions for all important outcomes

### Test Reliability

- [ ] Passes consistently when run multiple times
- [ ] Doesn't depend on other tests
- [ ] Doesn't depend on test execution order
- [ ] Cleans up resources (files, databases, etc.)
- [ ] Runs in reasonable time (< 5 seconds)

### Test Clarity

- [ ] Name describes what is being tested
- [ ] Assertions have descriptive failure messages
- [ ] Test data is clear and understandable
- [ ] Comments explain complex test setup
- [ ] Test is easy to understand

### Test Independence

- [ ] Creates its own test data
- [ ] Doesn't share state with other tests
- [ ] Can run in isolation
- [ ] Has proper setup and teardown

---

## Common Mistakes to Avoid

### ❌ Testing Implementation Details

```kotlin
// ❌ Bad - tests implementation
@Test
fun testViewModel() {
    val viewModel = GameViewModel()
    assertEquals(State.RUNNING, viewModel.state) // Implementation detail
}
```

### ❌ Hardcoded Sleep Statements

```kotlin
// ❌ Bad - slow and flaky
@Test
fun testWithSleep() = runTest {
    viewModel.startGame()
    delay(5000) // Too long, flaky
    assertEquals(State.RUNNING, viewModel.state)
}

// ✅ Good - use test dispatchers
@Test
fun testWithDispatchers() = runTest(UnconfinedTestDispatcher) {
    viewModel.startGame()

    // Verify immediately
    assertEquals(State.RUNNING, viewModel.state)
}
```

### ❌ Over-Mocking

```kotlin
// ❌ Bad - mocking entities
@Test
fun testWithMockedEntities() {
    val mockParticle = mockk<Particle>()
    every { mockParticle.x } returns 540f

    // Entities should be real, not mocked
    val gameState = GameState(particle = mockParticle)
}

// ✅ Good - using real entities
@Test
fun testWithRealEntities() {
    val particle = Particle(x = 540f, y = 1000f)
    val gameState = GameState(particle = particle)
}
```

### ❌ Testing Multiple Things

```kotlin
// ❌ Bad - testing multiple concerns
@Test
fun testEverything() {
    // Setup
    val gameState = GameState()
    val viewModel = GameViewModel(repository)

    // Test 1
    viewModel.startGame()
    assertTrue(viewModel.isPlaying)

    // Test 2
    val score = viewModel.getGameState().score
    assertTrue(score > 0)

    // Test 3
    viewModel.togglePause()
    assertTrue(viewModel.isPaused)
}

// ✅ Good - one test per concern
@Test
fun testGameStarts() { /* ... */ }
@Test
fun testScoreAccumulates() { /* ... */ }
@Test
fun testPauseToggles() { /* ... */ }
```

---

## Appendix

### Testing Resources

**Internal Documentation:**
- [TESTING.md](./TESTING.md) - This file
- [TEST_COVERAGE.md](./TEST_COVERAGE.md) - Coverage goals
- [COVERAGE_GAPS.md](./COVERAGE_GAPS.md) - Coverage analysis

**External Resources:**
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)
- [Compose UI Testing](https://developer.android.com/jetpack/compose/testing)
- [MockK Documentation](https://mockk.io/)
- [Android Testing Guide](https://developer.android.com/training/testing)

**Tools:**
- Gradle Test tasks
- JaCoCo for coverage
- Android Emulator
- Android Studio test runner

---

**Last Updated:** 2026-02-08
**Maintained By:** Development Team

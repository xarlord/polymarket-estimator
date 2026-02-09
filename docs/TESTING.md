# Testing Guide for Gravity Well

**Version:** 1.0
**Last Updated:** 2026-02-08
**Test Framework:** JUnit 5 + Compose UI Testing + MockK
**Target Coverage:** 95% minimum

---

## Table of Contents

1. [Quick Start](#quick-start)
2. [Running Tests Locally](#running-tests-locally)
3. [Writing New Tests](#writing-new-tests)
4. [Test Naming Conventions](#test-naming-conventions)
5. [Test Data Management](#test-data-management)
6. [Emulator Setup Guide](#emulator-setup-guide)
7. [Coverage Measurement](#coverage-measurement)
8. [CI/CD Integration](#cicd-integration)

---

## Quick Start

### Run All Tests

```bash
cd simpleGame
./gradlew test                    # Unit tests
./gradlew connectedAndroidTest     # Instrumented tests
```

### Run Specific Test Class

```bash
./gradlew test --tests "*GameplayTest*"
./gradlew connectedAndroidTest --tests "*MainMenuScreenTest*"
```

### Generate Coverage Report

```bash
./gradlew test jacocoTestReport
# Report: app/build/reports/jacoco/jacocoTestReport/html/index.html
```

---

## Running Tests Locally

### Prerequisites

1. **JDK 17** (Eclipse Temurin)
2. **Android SDK** (API 33+)
3. **Gradle 8.9** (included with project)
4. **Kotlin 2.1.0**

### Unit Tests

**Location:** `simpleGame/app/src/test/`

**Run all unit tests:**
```bash
cd simpleGame
./gradlew testStandardDebugUnitTest
```

**Run specific test:**
```bash
./gradlew test --tests "*GameplayTest"
./gradlew test --tests "*GameplayTest.accumulates score during gameplay*"
```

**Run with coverage:**
```bash
./gradlew testStandardDebugUnitTest jacocoTestReport
```

**Run with verbose output:**
```bash
./gradlew test --info --stacktrace
```

### Instrumented Tests

**Location:** `simpleGame/app/src/androidTest/`

**Requirements:**
- Android emulator running OR physical device connected
- API 29+ recommended (project uses API 33)

**Check for devices:**
```bash
adb devices
```

**Start emulator (if needed):**
```bash
emulator -avd Pixel_7_Pro
```

**Run all instrumented tests:**
```bash
cd simpleGame
./gradlew connectedStandardDebugAndroidTest
```

**Run specific test:**
```bash
./gradlew connectedAndroidTest --tests "*GameplayEmulatorTest*"
```

### Test Execution Scripts

For convenience, use the pre-built test scripts in `scripts/testing/`:

**Windows (PowerShell):**
```powershell
# Quick sanity check (< 2 minutes)
.\scripts\testing\run-smoke-tests.ps1

# Full validation (~10 minutes)
.\scripts\testing\run-regression-tests.ps1

# Coverage verification (~15 minutes)
.\scripts\testing\run-coverage-tests.ps1

# Complete suite (~30 minutes)
.\scripts\testing\run-full-tests.ps1 -SkipEmulator
```

**Linux/CI (Bash):**
```bash
# Complete suite (~30 minutes)
./scripts/testing/run-full-tests.sh --skip-emulator
```

---

## Writing New Tests

### Unit Tests

**Location:** `simpleGame/app/src/test/java/com/gravitywell/game/`

**Template:**
```kotlin
package com.gravitywell.game.feature

import com.gravitywell.game.domain.entity.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.DisplayName
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@DisplayName("Feature Tests")
class FeatureTest {

    @Test
    fun `feature does something expected`() = runTest {
        // Arrange
        val input = createTestInput()

        // Act
        val result = featureUnderTest(input)

        // Assert
        assertEquals(expected, result)
    }

    @Test
    fun `feature handles edge case`() = runTest {
        // Arrange
        val edgeCaseInput = createEdgeCaseInput()

        // Act
        val result = featureUnderTest(edgeCaseInput)

        // Assert
        assertTrue(result.isValid, "Edge case should be handled")
    }
}
```

### Instrumented Tests (UI)

**Location:** `simpleGame/app/src/androidTest/java/com/gravitywell/game/`

**Template:**
```kotlin
package com.gravitywell.game.presentation.feature

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeatureScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun button_isDisplayed() {
        composeTestRule.setContent {
            FeatureScreen(
                onButtonClick = {}
            )
        }

        composeTestRule.onNodeWithText("BUTTON TEXT")
            .assertIsDisplayed()
    }

    @Test
    fun button_triggersAction_whenClicked() {
        var clicked = false
        composeTestRule.setContent {
            FeatureScreen(
                onButtonClick = { clicked = true }
            )
        }

        composeTestRule.onNodeWithText("BUTTON TEXT")
            .performClick()

        assertTrue(clicked, "Expected click to trigger action")
    }
}
```

### Emulator Tests (Gameplay)

**Location:** `simpleGame/app/src/androidTest/java/com/gravitywell/game/`

**Template:**
```kotlin
package com.gravitywell.game.gameplay

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gravitywell.game.presentation.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameplayFeatureTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun userScenario_performsAction() {
        // Navigate to game
        composeTestRule.onNodeWithText("PLAY")
            .assertIsDisplayed()
            .performClick()

        // Wait for game screen
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithContentDescription("Game Canvas")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Perform gameplay action
        composeTestRule.onRoot()
            .performClick()

        // Verify result
        composeTestRule.onNodeWithText("EXPECTED RESULT")
            .assertIsDisplayed()
    }
}
```

---

## Test Naming Conventions

### Unit Tests

**Format:** `<methodName>_<condition>_<Result>()`

**Examples:**
- ✅ `accumulates score during gameplay()`
- ✅ `collecting multiple wells accumulates score()`
- ✅ `game_over_when_particleOutOfBounds()`
- ✅ `pause_freezesGameState_whenPaused()`

**Guidelines:**
- Use backticks `` `` `` for test names (JUnit 5 feature)
- Start with the feature/method being tested
- Include the scenario or condition being tested
- End with the expected result
- Use present tense verbs (accumulates, collects, handles)

### Instrumented Tests

**Format:** `<component>_<feature>_<condition>()`

**Examples:**
- ✅ `button_isDisplayed()`
- ✅ `playButton_triggersCallback_whenClicked()`
- ✅ `mainMenuTitle_isCentered()`
- ✅ `score_updatesWithGameState()`

**Guidelines:**
- Use camelCase (no backticks for instrumented tests - DEX limitation)
- Start with the component name
- Describe what is being tested
- Include the condition or scenario if needed

### Integration Tests

**Format:** `<feature>_<flow>_<Result>()`

**Examples:**
- ✅ `firstTimeUser_journeyFromLaunchToGame()`
- ✅ `returningUser_beatsHighScore_whenPlaying()`
- ✅ `multiSession_accumulatesStats_correctly()`

**Guidelines:**
- Describe the integration feature
- Describe the flow or scenario
- Describe the expected outcome

---

## Test Data Management

### Test Data Builders

Use factory functions and builders for test data:

```kotlin
// Test data factory
object TestDataFactory {
    fun createGameState(
        score: Int = 0,
        distance: Float = 0f,
        status: GameStatus = GameStatus.PLAYING
    ): GameState {
        return GameState(
            score = score,
            distance = distance,
            status = status,
            particle = Particle(x = 540f, y = 1000f)
        )
    }

    fun createGravityWell(
        id: String = "well1",
        x: Float = 540f,
        y: Float = 1000f,
        radius: Float = 100f
    ): GravityWell {
        return GravityWell(id, x, y, radius)
    }
}

// Use in tests
@Test
fun testWithFactory() = runTest {
    val gameState = TestDataFactory.createGameState(score = 100)

    val result = repository.updateGameState(gameState)

    assertEquals(100, result.score)
}
```

### Mock Objects

Use MockK for mocking:

```kotlin
import io.mockk.*
import io.mockk.every

@Test
fun testWithMock() = runTest {
    // Arrange
    val mockRepository = mockk<GameRepository>()
    every { mockRepository.observeGameState() } returns flowOf(
        GameState(score = 100)
    )

    // Act
    val viewModel = GameViewModel(
        repository = mockRepository,
        gamePhysicsUseCase = mockPhysicsUseCase,
        endGameUseCase = mockEndGameUseCase
    )

    viewModel.startGame()

    // Assert
    coVerify { mockRepository.updateGameState(any()) }
}
```

### Test Constants

Define constants for test values:

```kotlin
object TestConstants {
    // Screen dimensions
    const val SCREEN_WIDTH = 1080f
    const val SCREEN_HEIGHT = 2340f

    // Particle values
    const val PARTICLE_START_X = 540f
    const val PARTICLE_START_Y = 1000f
    const val PARTICLE_RADIUS = 12f

    // Game values
    const val DEFAULT_STREAK = 0
    const val INITIAL_SCORE = 0
    const val INITIAL_DISTANCE = 0f

    // Timing
    const val DELTA_TIME_60FPS = 0.016f
    const val DELTA_TIME_30FPS = 0.033f

    // Collision thresholds
    const val COLLISION_DISTANCE = 40f // particle.radius + entity.radius
}
```

---

## Emulator Setup Guide

### Prerequisites

1. **Android Studio** installed
2. **Android SDK** installed (API 29+)
3. **Hardware Acceleration** enabled (VT-x/AMD-V)

### Creating Emulator

**Recommended Configuration:**
- **Device:** Pixel 7 Pro
- **System Image:** API 33 (Android 13)
- **RAM:** 4096 MB or higher
- **VM Heap:** 512 MB
- **Graphics:** Hardware - GLES 2.0

**Steps:**
1. Open Android Studio
2. Tools → Device Manager
3. Create Device Virtual Device
4. Choose Pixel 7 Pro
5. Select API 33 system image
6. Finish configuration

### Running Emulator

**From Android Studio:**
- Click the emulator play button

**From Command Line:**
```bash
# List available emulators
emulator -list-avds

# Start specific emulator
emulator -avd Pixel_7_Pro

# Start in background (no GUI)
emulator -avd Pixel_7_Pro -no-window -gpu swiftshader_indirect
```

### Emulator Tips

**For faster tests:**
- Use `-no-window` flag (headless mode)
- Use `-gpu swiftshader_indirect` (software rendering)
- Use `-no-audio` (disable audio)

**For debugging:**
- Run with GUI to see visual state
- Enable developer options on emulator
- Use Layout Inspector in Android Studio

---

## Coverage Measurement

### Running Coverage Reports

**Unit test coverage:**
```bash
cd simpleGame
./gradlew testStandardDebugUnitTest jacocoTestReport
```

**HTML report location:**
```
simpleGame/app/build/reports/jacoco/jacocoTestReport/html/index.html
```

**View in browser:**
```bash
# Linux/macOS
open simpleGame/app/build/reports/jacoco/jacocoTestReport/html/index.html

# Windows
start simpleGame/app/build/reports/jacoco/jacocoTestReport/html/index.html
```

### Coverage Verification

**Enforce 80% minimum:**
```bash
./gradlew jacocoTestCoverageVerification
```

**Coverage thresholds (from build.gradle.kts):**
- Overall: 80% minimum
- Domain layer: 95% minimum

### Coverage Targets

**Current Status:**
- Estimated coverage: ~80-85%
- Target: 95% minimum
- Gap: ~40 additional tests needed

**See `docs/COVERAGE_GAPS.md` for detailed analysis.**

---

## CI/CD Integration

### Jenkins Multi-Agent CI/CD

**Configuration:** `Jenkinsfile` in project root

**Platform:** Jenkins with 3 agents
- agent-build (2 executors) - Build APKs
- agent-test (2 executors) - Run tests
- agent-util (2 executors) - Quality checks

**Pipeline stages:**
1. Pre-Flight Checks - Environment validation
2. Checkout - Source code retrieval
3. Security Scan - Secret and vulnerability scanning
4. Build APK - Compile Standard Debug APK
5. Test Execution - Unit tests + coverage
6. Android Lint - Code quality checks
7. Quality Gates - Enforce 95% coverage, all tests pass
8. Self-Healing - Cleanup and preparation

**Coverage enforcement:** 95% minimum (blocks build if below)

**Access:**
- Local: http://localhost:8080
- Remote (Tailscale): http://pepe-pc.tail5e0de4.ts.net:8080

**Monitoring:**
- Grafana: http://localhost:3001 (admin/admin)
- Prometheus: http://localhost:9090

**See:** `docs/JENKINS_CI.md` for complete Jenkins documentation

### GitHub Actions (Not Used)

**Status:** Not configured for this project
**CI/CD:** Handled by Jenkins multi-agent pipeline

---

## Troubleshooting

### Common Issues

#### Issue: "Could not determine the dependencies of task 'testDebugUnitTest'"

**Solution:** Use the correct task name for Standard variant:
```bash
# Wrong (for Debug variant)
./gradlew testDebugUnitTest

# Correct (for Standard variant)
./gradlew testStandardDebugUnitTest
```

#### Issue: Emulator tests timeout

**Solutions:**
- Ensure emulator is running: `adb devices`
- Use API 29 emulator (not higher)
- Increase timeout in test if needed

#### Issue: Tests fail on Windows with file lock

**Solution:** This is a known issue. Use CI/Linux or Android Studio.

#### Issue: Coverage report not generated

**Solutions:**
1. Run tests first: `./gradlew testStandardDebugUnitTest`
2. Then generate report: `./gradlew jacocoTestReport`
3. Check output: `simpleGame/app/build/reports/jacoco/`

### Getting Help

**Resources:**
- `docs/COVERAGE_GAPS.md` - Coverage analysis
- `scripts/testing/README.md` - Test script documentation
- `task_plan.md` - Complete testing plan
- `progress.md` - Implementation progress

---

## Best Practices

### Test Organization

**By Layer:**
```
test/
├── domain/
│   ├── entity/          # Entity tests
│   └── usecase/         # Use case tests
├── data/
│   └── repository/      # Repository tests
├── presentation/
│   ├── viewmodel/       # ViewModel tests
│   └── ui/              # UI tests (if using Robolectric)
└── integration/         # Integration tests
```

**By Type:**
- Unit tests: `src/test/`
- Instrumented tests: `src/androidTest/`
- Shared test utilities: `src/sharedTest/` (if needed)

### Test Speed

**Guidelines:**
- Unit tests should run in < 2 minutes total
- Each test should complete in < 5 seconds
- Avoid Thread.sleep() in tests
- Use test dispatchers for coroutines

### Test Isolation

**Each test should:**
1. Create its own test data
2. Not depend on other tests
3. Clean up after itself
4. Be runnable independently

### Testing Practices

**DO:**
- Test one thing per test
- Use descriptive test names
- Arrange-Act-Assert pattern
- Test both success and failure cases
- Mock external dependencies

**DON'T:**
- Test multiple things in one test
- Use hardcoded sleep statements
- Test implementation details
- Depend on test execution order
- Share state between tests

---

## Appendix

### Useful Gradle Commands

```bash
# List all test tasks
./gradlew tasks --group=verification

# Run specific test class
./gradlew test --tests "*GameplayTest"

# Run with coverage
./gradlew test jacocoTestReport

# Run instrumented tests
./gradlew connectedAndroidTest

# Generate lint report
./gradlew lint

# Clean build outputs
./gradlew clean
```

### Test Report Locations

**Unit Test Reports:**
```
simpleGame/app/build/reports/tests/test/index.html
simpleGame/app/build/test-results/test/
```

**Instrumented Test Reports:**
```
simpleGame/app/build/reports/androidTests/connected/index.html
simpleGame/app/build/reports/androidTests/connected/
```

**Coverage Reports:**
```
simpleGame/app/build/reports/jacoco/jacocoTestReport/html/index.html
simpleGame/app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml
```

**Lint Reports:**
```
simpleGame/app/build/reports/lint-results.html
simpleGame/app/build/reports/lint-results-*.html
```

---

## Related Documentation

- [COVERAGE_GAPS.md](./COVERAGE_GAPS.md) - Coverage analysis
- [TEST_STANDARDS.md](./TEST_STANDARDS.md) - Testing standards
- [TEST_COVERAGE.md](./TEST_COVERAGE.md) - Coverage goals
- [scripts/testing/README.md](../scripts/testing/README.md) - Test scripts guide
- [task_plan.md](../task_plan.md) - Complete testing plan

---

**Last Updated:** 2026-02-08
**Maintained By:** Development Team

# Simple Android Game - Technical Architecture Summary

**Goal**: Build a simple yet engaging Android game with 100% test coverage.

**Status**: Technical architecture complete. Ready for implementation.

---

## Quick Reference

### Tech Stack
- **Framework**: Jetpack Compose + Canvas API
- **Language**: Kotlin 2.1.0
- **Architecture**: Clean Architecture + MVI
- **DI**: Hilt 2.52
- **Testing**: JUnit 5 + MockK + Turbine + Compose Testing

### Coverage Targets
- **Domain Layer**: 95-100% (pure unit tests)
- **Data Layer**: 80-90% (unit + integration)
- **Presentation**: 70-85% (ViewModel unit + UI tests)

### Test Distribution
- 60% Unit Tests (business logic)
- 20% UI Tests (Compose testing)
- 10% Integration Tests (cross-layer)
- 5% E2E Tests (critical user flows)
- 5% Gameplay Tests (mechanics verification)

---

## Project Structure

```
app/src/
├── main/java/com/simplegame/
│   ├── domain/          # Pure business logic (95-100% coverage)
│   │   ├── model/       # Immutable data classes
│   │   ├── usecase/     # Business logic orchestration
│   │   ├── service/     # Game engines (physics, collision)
│   │   └── repository/  # Repository interfaces
│   ├── data/            # Data access (80-90% coverage)
│   │   ├── repository/  # Repository implementations
│   │   ├── datasource/  # Room DAOs, DataStore
│   │   └── mapper/      # Entity ↔ Domain mapping
│   └── presentation/    # UI layer (70-85% coverage)
│       ├── game/        # Game screen, ViewModel, components
│       ├── menu/        # Main menu, settings
│       ├── common/      # Shared UI components, navigation
│       └── di/          # Hilt modules
├── test/                # Unit tests (local JVM)
└── androidTest/         # Instrumented tests (UI, integration, E2E)
```

---

## Key Dependencies

```kotlin
// Core
implementation("androidx.compose.ui:ui")
implementation("androidx.compose.material3:material3")
implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

// Testing
testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
testImplementation("io.mockk:mockk:1.13.12")
testImplementation("app.cash.turbine:turbine:1.1.0")
androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.7.5")
```

---

## Testing Commands

```bash
# Unit tests with coverage
./gradlew test jacocoTestReport

# Verify coverage thresholds
./gradlew jacocoTestCoverageVerification

# Instrumented tests
./gradlew connectedAndroidTest

# View coverage report
open app/build/reports/jacoco/jacocoTestReport/html/index.html
```

---

## Documentation

1. **TECHNICAL_ARCHITECTURE.md** - Complete technical specification
2. **TESTING_COVERAGE_PLAN.md** - Detailed testing implementation guide
3. **task_plan.md** - Project phases and task breakdown
4. **findings.md** - Research findings and decisions
5. **progress.md** - Session progress log

---

## Next Steps

1. Select game concept and mechanics (Phase 1)
2. Implement project structure and dependencies
3. Begin core development (Phase 3)
4. Implement testing strategy (Phase 4)

---

## Sources

- [Android Developers Compose Testing](https://developer.android.com/develop/ui/compose/testing)
- [Kotlin Multiplatform Testing 2025](https://www.kmpship.app/blog/kotlin-multiplatform-testing-guide-2025)
- [Complete Android Testing Strategies](https://medium.com/codetodeploy/the-complete-guide-to-android-testing-strategies-building-bulletproof-apps-98d42375cd49)
- [Mobile Game Testing Checklist](https://qawerk.com/blog/mobile-game-testing-detailed-qa-checklist/)
- [Android Test Coverage GitHub Actions](https://medium.com/@jiusonggao/android-test-coverage-report-with-github-actions-ci-2ce9d2ef9c4f)

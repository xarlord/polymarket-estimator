# Test Execution Scripts

This directory contains automated test execution scripts for the Gravity Well game project.

## Available Scripts

### Windows (PowerShell)

- **`run-smoke-tests.ps1`** - Quick sanity check (< 2 minutes)
  - Runs critical unit tests
  - Runs critical UI tests (if emulator available)
  - Verifies build

- **`run-regression-tests.ps1`** - Full validation (~10 minutes)
  - Runs all unit tests (~39 tests)
  - Runs all instrumented tests (~50 tests)
  - Runs lint checks
  - Verifies build

- **`run-coverage-tests.ps1`** - Coverage verification (~15 minutes)
  - Runs all tests with JaCoCo coverage
  - Verifies 95% minimum coverage
  - Generates HTML coverage report
  - Note: May fail on Windows due to file lock issues

- **`run-full-tests.ps1`** - Complete test suite (~30 minutes)
  - Runs all tests (~291 tests total)
  - Unit tests (~39 tests)
  - Instrumented tests (~50 tests)
  - Performance tests (~55 tests)
  - Integration tests (~67 tests)
  - UI component tests (~80 tests)
  - Lint checks
  - Build verification

### Linux/CI (Bash)

- **`run-full-tests.sh`** - Complete test suite for CI/Linux
  - Same as `run-full-tests.ps1` but for bash
  - Optimized for CI environments
  - Handles file paths correctly on Linux

## Usage

### Windows

```powershell
# From project root
.\scripts\testing\run-smoke-tests.ps1
.\scripts\testing\run-regression-tests.ps1
.\scripts\testing\run-coverage-tests.ps1
.\scripts\testing\run-full-tests.ps1

# With options
.\scripts\testing\run-full-tests.ps1 -SkipEmulator -SkipPerformance
.\scripts\testing\run-regression-tests.ps1 -Verbose
```

### Linux/CI

```bash
# From project root
./scripts/testing/run-full-tests.sh

# With options
./scripts/testing/run-full-tests.sh --skip-emulator --skip-performance
```

## Script Options

### Common Options (Windows)

- `-Verbose` - Enable verbose output
- `-SkipEmulator` - Skip emulator-based tests
- `-SkipPerformance` - Skip performance tests

### Common Options (Linux/CI)

- `--verbose` - Enable verbose output
- `--skip-emulator` - Skip emulator-based tests
- `--skip-performance` - Skip performance tests

## Test Suites

### Smoke Tests
**Purpose:** Quick sanity check before committing
**Time:** < 2 minutes
**Tests:** ~10-20 critical tests

**When to run:**
- Before committing code
- After making small changes
- Quick validation

### Regression Tests
**Purpose:** Full validation of all functionality
**Time:** ~10 minutes
**Tests:** ~90 tests

**When to run:**
- Before creating a pull request
- After significant changes
- Full validation pass

### Coverage Tests
**Purpose:** Verify code coverage meets 95% minimum
**Time:** ~15 minutes
**Tests:** All tests with JaCoCo

**When to run:**
- Before major releases
- On CI/CD pipeline
- Coverage analysis

**Note:** Coverage measurement may fail on Windows due to file lock issues. Run on CI/Linux for accurate results.

### Full Tests
**Purpose:** Complete test suite including performance
**Time:** ~30 minutes
**Tests:** ~291 tests

**When to run:**
- Before releases
- Nightly builds
- Complete validation

## CI/CD Integration

### GitHub Actions Example

```yaml
name: Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest

    steps:
      - uses: actions/checkout@v3

      - name: Set up JDK
        uses: actions/setup-java@v3
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Run full tests
        run: ./scripts/testing/run-full-tests.sh --skip-emulator

      - name: Upload coverage reports
        uses: actions/upload-artifact@v3
        with:
          name: coverage-reports
          path: simpleGame/app/build/reports/jacoco/
```

## Emulator Requirements

For scripts that run instrumented tests:

1. **Start emulator:**
   ```bash
   emulator -avd Pixel_7_Pro
   ```

2. **Or use script with auto-start:**
   ```bash
   # The script will check for running emulator
   # If not found, instrumented tests are skipped
   ```

## Coverage Reports

After running coverage tests:

1. HTML report location:
   ```
   simpleGame/app/build/reports/jacoco/jacocoTestReport/html/index.html
   ```

2. View in browser:
   ```bash
   # Linux
   xdg-open simpleGame/app/build/reports/jacoco/jacocoTestReport/html/index.html

   # Windows (opens automatically)
   # Report opens in default browser
   ```

## Test Results

All test results are saved to:
```
simpleGame/app/build/reports/tests/
```

### HTML Reports

- **Unit tests:** `simpleGame/app/build/reports/tests/test/index.html`
- **Instrumented tests:** `simpleGame/app/build/reports/androidTests/connected/index.html`

### XML Reports (for CI)

- **Unit tests:** `simpleGame/app/build/test-results/test/`
- **Instrumented tests:** `simpleGame/app/build/outputs/androidTest-results/`

## Troubleshooting

### Windows File Lock Issues

**Problem:** `output.bin` locked during test execution

**Solution:**
1. Run tests on CI/Linux environment
2. Use `-SkipEmulator` flag to skip instrumented tests
3. Close Android Studio before running tests

### Emulator Not Detected

**Problem:** "No emulator detected, skipping instrumented tests"

**Solution:**
1. Start emulator: `emulator -avd Pixel_7_Pro`
2. Verify with: `adb devices`
3. Check emulator is running

### Gradle Daemon Issues

**Problem:** Gradle daemon not responding

**Solution:**
```bash
# Stop all daemons
./gradlew --stop

# Run tests again
./scripts/testing/run-full-tests.sh
```

## Performance Baselines

Expected execution times (approximate):

| Test Suite | Time | Tests |
|------------|------|-------|
| Smoke Tests | < 2 min | ~10-20 |
| Regression Tests | ~10 min | ~90 |
| Coverage Tests | ~15 min | ~90 + coverage |
| Full Tests | ~30 min | ~291 |

## Continuous Integration Strategy

### On Every Pull Request
- Run: Smoke tests + lint
- Time: < 5 minutes
- Purpose: Quick validation

### On Merge to Main
- Run: Full test suite + coverage
- Time: ~30 minutes
- Purpose: Complete validation

### Nightly Build
- Run: Full suite + performance benchmarks
- Time: ~45 minutes
- Purpose: Performance tracking

### Weekly
- Run: Coverage trends analysis
- Time: ~20 minutes
- Purpose: Coverage monitoring

## Support

For issues or questions about test execution:

1. Check the troubleshooting section above
2. Review test logs in `simpleGame/app/build/reports/`
3. Check CI/CD logs for GitHub Actions runs
4. Review test documentation in `TESTING.md` (if available)

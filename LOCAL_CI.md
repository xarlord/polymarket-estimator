# Local CI/CD Scripts

Complete local development CI/CD pipeline for Gravity Well Android game.

## 🚀 Quick Start

```powershell
# Run complete CI pipeline
.\scripts\local-ci\run-all.ps1

# Or on Linux/macOS
./scripts/local-ci/run-all.sh
```

## 📋 Table of Contents

- [Overview](#overview)
- [Prerequisites](#prerequisites)
- [Available Scripts](#available-scripts)
- [Usage Examples](#usage-examples)
- [Output Locations](#output-locations)
- [Coverage Requirements](#coverage-requirements)
- [Troubleshooting](#troubleshooting)
- [FAQ](#faq)

---

## Overview

These scripts migrate the GitHub Actions CI/CD pipeline to local development, enabling faster feedback loops during development.

### Features

- ✅ **Build** - Compile APKs (debug/release, standard/amazon)
- ✅ **Test** - Unit tests, instrumented tests, coverage reports
- ✅ **Lint** - Android code quality checks
- ✅ **Security** - Vulnerability scanning with Trivy
- ✅ **Pre-commit hooks** - Quick validation before commits

### What's Migrated

| Component | Status | Notes |
|-----------|--------|-------|
| Build | ✅ Migrated | Full support |
| Unit Tests | ✅ Migrated | JUnit 5 |
| Instrumented Tests | ✅ Migrated | Requires emulator |
| Coverage | ✅ Migrated | JaCoCo with 90% minimum |
| Lint | ✅ Migrated | Android lint |
| Security | ✅ Migrated | Trivy scanner |
| Slack Notifications | ❌ Removed | Not needed locally |
| Play Store Deploy | ⏳ Deferred | Phase 10 (future) |

---

## Prerequisites

### Required

- **Java 17** (Temurin distribution recommended)
- **Android SDK** (API 34)
- **PowerShell 5.1+** (Windows) or **Bash** (Linux/macOS)

### Optional

- **Android Emulator** - For instrumented tests
- **Trivy** - For security scanning (auto-installed if missing)
- **Git Hooks** - For pre-commit validation

### Verify Installation

```powershell
# Check Java version
java -version  # Should show 17

# Check Android SDK
adb version    # Should show Android Debug Bridge

# Check Gradle wrapper (in simpleGame directory)
.\gradlew.bat --version   # Windows
./gradlew --version       # Linux/macOS
```

---

## Available Scripts

### Core Scripts

| Script | Purpose | Windows | Linux/macOS |
|--------|---------|---------|-------------|
| `build` | Compile APKs | `build.ps1` | `build.sh` |
| `test` | Run tests & coverage | `test.ps1` | `test.sh` |
| `lint` | Code quality checks | `lint.ps1` | `lint.sh` |
| `security` | Vulnerability scan | `security.ps1` | `security.sh` |
| `run-all` | Complete pipeline | `run-all.ps1` | `run-all.sh` |

### Git Hooks

| Script | Purpose | Windows | Linux/macOS |
|--------|---------|---------|-------------|
| `pre-commit` | Quick validation before commit | `pre-commit.ps1` | `pre-commit.sh` |
| `install-git-hooks` | Install pre-commit hook | `install-git-hooks.ps1` | `install-git-hooks.sh` |

### Test Execution Scripts (Phase 8)

| Script | Purpose | Duration | When to Use |
|--------|---------|----------|-------------|
| `run-smoke-tests` | Quick sanity check | < 2 min | Rapid iteration, basic validation |
| `run-regression-tests` | Full validation | ~10 min | Before commits, PR validation |
| `run-coverage-tests` | Coverage verification | ~15 min | Before PRs, coverage review |
| `run-full-tests` | Complete suite | ~30 min | Final validation, pre-release |

**Location:** `scripts/testing/`

**PowerShell (Windows):**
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

**Bash (Linux/macOS):**
```bash
# Complete suite (~30 minutes)
./scripts/testing/run-full-tests.sh --skip-emulator
```

**Documentation:** See `scripts/testing/README.md` for detailed usage

---

## Usage Examples

### Build Scripts

#### PowerShell (Windows)

```powershell
# Build standard debug APK
.\scripts\local-ci\build.ps1

# Build amazon release APK
.\scripts\local-ci\build.ps1 -Flavor amazon -BuildType release

# Build without Gradle daemon
.\scripts\local-ci\build.ps1 -NoDaemon
```

#### Bash (Linux/macOS)

```bash
# Build standard debug APK
./scripts/local-ci/build.sh

# Build amazon release APK
./scripts/local-ci/build.sh amazon release

# Build without Gradle daemon
./scripts/local-ci/build.sh standard debug --no-daemon
```

### Test Scripts

#### PowerShell

```powershell
# Run all tests (unit + instrumented)
.\scripts\local-ci\test.ps1

# Run unit tests only (skip instrumented)
.\scripts\local-ci\test.ps1 -SkipInstrumented

# Skip coverage verification
.\scripts\local-ci\test.ps1 -SkipCoverage
```

#### Bash

```bash
# Run all tests
./scripts/local-ci/test.sh

# Run unit tests only
./scripts/local-ci/test.sh --skip-instrumented

# Skip coverage verification
./scripts/local-ci/test.sh --skip-coverage
```

### Lint Scripts

#### PowerShell

```powershell
# Lint standard flavor
.\scripts\local-ci\lint.ps1

# Lint amazon flavor
.\scripts\local-ci\lint.ps1 -Flavor amazon
```

#### Bash

```bash
# Lint standard flavor
./scripts/local-ci/lint.sh

# Lint amazon flavor
./scripts/local-ci/lint.sh amazon
```

### Security Scripts

#### PowerShell

```powershell
# Run security scan (will prompt to install Trivy if missing)
.\scripts\local-ci\security.ps1

# Auto-install Trivy without prompting
.\scripts\local-ci\security.ps1 -AutoInstall

# Generate SARIF report
.\scripts\local-ci\security.ps1 -OutputFormat sarif

# Fail on critical vulnerabilities
.\scripts\local-ci\security.ps1 -FailOnVulnerabilities
```

#### Bash

```bash
# Run security scan
./scripts/local-ci/security.sh

# Auto-install Trivy
./scripts/local-ci/security.sh --auto-install

# Generate SARIF report
./scripts/local-ci/security.sh --format sarif

# Fail on critical vulnerabilities
./scripts/local-ci/security.sh --fail-on-vuln
```

### Complete Pipeline

#### PowerShell

```powershell
# Run all checks
.\scripts\local-ci\run-all.ps1

# Amazon flavor, skip instrumented tests
.\scripts\local-ci\run-all.ps1 -Flavor amazon -SkipInstrumented

# Skip security scan
.\scripts\local-ci\run-all.ps1 -SkipSecurity
```

#### Bash

```bash
# Run all checks
./scripts/local-ci/run-all.sh

# Amazon flavor, skip instrumented tests
./scripts/local-ci/run-all.sh amazon debug --skip-instrumented

# Skip security scan
./scripts/local-ci/run-all.sh standard debug --skip-security
```

### Git Hooks

#### Install Pre-Commit Hook

```powershell
# PowerShell
.\scripts\local-ci\install-git-hooks.ps1

# Bash
./scripts/local-ci/install-git-hooks.sh
```

#### Remove Pre-Commit Hook

```powershell
# PowerShell
.\scripts\local-ci\install-git-hooks.ps1 -Uninstall

# Bash
./scripts/local-ci/install-git-hooks.sh --uninstall
```

#### Bypass Hook

```bash
git commit --no-verify
```

---

## Output Locations

### Build Artifacts

| Artifact | Location |
|----------|----------|
| Debug APK (Standard) | `simpleGame/app/build/outputs/apk/standard/debug/*.apk` |
| Release APK (Standard) | `simpleGame/app/build/outputs/apk/standard/release/*.apk` |
| Debug APK (Amazon) | `simpleGame/app/build/outputs/apk/amazon/debug/*.apk` |
| Release APK (Amazon) | `simpleGame/app/build/outputs/apk/amazon/release/*.apk` |

### Test Results

| Output | Location |
|--------|----------|
| Test Results | `simpleGame/app/build/test-results/` |
| Test Reports | `simpleGame/app/build/reports/tests/` |
| Coverage Report (XML) | `simpleGame/app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml` |
| Coverage Report (HTML) | `simpleGame/app/build/reports/jacoco/jacocoTestReport/index.html` |

### Lint Results

| Output | Location |
|--------|----------|
| Lint Report (HTML) | `simpleGame/app/build/reports/lint-results-*.html` |
| Lint Report (XML) | `simpleGame/app/build/reports/lint-results-*.xml` |

### Security Results

| Output | Location |
|--------|----------|
| SARIF Report | `build/reports/security/trivy-results.sarif` |

---

## Coverage Requirements

### Current Thresholds

| Metric | Threshold | Enforcement |
|--------|-----------|-------------|
| **Minimum Coverage** | 90% | ✅ Enforced (build fails) |
| **Warning Threshold** | 95% | ⚠️ Warning shown |
| **Target Coverage** | 100% | 🎯 Ultimate goal |

### Enforcement Behavior

```
< 90% → ✗ FAIL - Build fails, must improve
90-94% → ✓ PASS - Acceptable, below target
95-99% → ⚠ WARNING - Good, but not at target
100%   → 🎯 EXCELLENT - Target achieved!
```

### Viewing Coverage Reports

1. Open HTML report in browser:
   ```
   simpleGame/app/build/reports/jacoco/jacocoTestReport/index.html
   ```

2. Review coverage by package, class, and method

3. Focus on red (uncovered) areas to improve

### Improving Coverage

```powershell
# Run tests with coverage
.\scripts\local-ci\test.ps1

# View HTML report
start simpleGame\app\build\reports\jacoco\jacocoTestReport\index.html

# Write tests for uncovered code
# Re-run to verify improvement
```

---

## Troubleshooting

### Common Issues

#### 1. Java Version Mismatch

**Problem:**
```
ERROR: Java 17 is recommended. You may have: 11.0.12
```

**Solution:**
```powershell
# Install Java 17 Temurin
# Windows: Download from https://adoptium.net/
# macOS: brew install --cask temurin17
# Linux: sudo apt install openjdk-17-jdk

# Verify installation
java -version
```

#### 2. Gradle Daemon Issues

**Problem:**
```
ERROR: Gradle build failed - daemon already running
```

**Solution:**
```powershell
# Stop all Gradle daemons
.\gradlew.bat --stop   # Windows
./gradlew --stop       # Linux/macOS

# Re-run with --no-daemon flag
.\scripts\local-ci\build.ps1 -NoDaemon
```

#### 3. No Android Emulator Found

**Problem:**
```
⚠ No emulator detected. Skipping instrumented tests.
```

**Solution:**
```powershell
# Option 1: Start emulator
emulator -avd <avd_name>

# Option 2: Skip instrumented tests
.\scripts\local-ci\test.ps1 -SkipInstrumented

# Option 3: Use physical device
# Connect via USB, enable USB debugging
adb devices  # Should show your device
```

#### 4. Trivy Not Installed

**Problem:**
```
⚠ Trivy is not installed
```

**Solution:**
```powershell
# Option 1: Auto-install (recommended)
.\scripts\local-ci\security.ps1 -AutoInstall

# Option 2: Manual install
# Windows (Chocolatey)
choco install trivy

# macOS (Homebrew)
brew install trivy

# Linux
curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
```

#### 5. Coverage Below 90%

**Problem:**
```
✗ FAIL: Coverage 85.32% is below 90% minimum
```

**Solution:**
```powershell
# Option 1: View coverage report to see what's missing
start simpleGame\app\build\reports\jacoco\jacocoTestReport\index.html

# Option 2: Skip coverage verification (temporary)
.\scripts\local-ci\test.ps1 -SkipCoverage

# Option 3: Write more tests to improve coverage
# Focus on classes with lowest coverage
```

#### 6. Lint Errors Blocking Build

**Problem:**
```
⚠ Lint found issues
```

**Solution:**
```powershell
# Option 1: View HTML report
start simpleGame\app\build\reports\lint-results-*.html

# Option 2: Suppress lint issues (use sparingly)
# Add @Suppress annotation in code

# Option 3: Fix lint issues
# Review report and address each issue
```

#### 7. Gradle Out of Memory

**Problem:**
```
ERROR: java.lang.OutOfMemoryError: Java heap space
```

**Solution:**
```powershell
# Edit simpleGame/gradle.properties
# Add or modify:
org.gradle.jvmargs=-Xmx4096m -XX:MaxMetaspaceSize=512m

# Then re-run
.\scripts\local-ci\build.ps1
```

---

## FAQ

### Q: Why migrate CI/CD to local?

**A:** Faster feedback loops during development. Instead of pushing code and waiting for GitHub Actions (5-10 minutes), you can run the same checks locally in seconds.

### Q: Do I still need GitHub Actions?

**A:** Yes, for:
- Play Store deployment (Phase 10 - future)
- PR automation (coverage comments)
- Cross-platform validation
- Historical build data

### Q: Can I customize the coverage thresholds?

**A:** Yes! Edit `simpleGame/app/build.gradle.kts`:
```kotlin
tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    violationRules {
        rule {
            limit {
                minimum = "0.90".toBigDecimal()  // Change to your threshold
            }
        }
    }
}
```

### Q: How do I skip instrumented tests?

**A:** Use the `-SkipInstrumented` flag:
```powershell
.\scripts\local-ci\test.ps1 -SkipInstrumented
```

### Q: What's the difference between `run-all` and individual scripts?

**A:** `run-all` executes all checks in sequence with a single report. Individual scripts are useful for:
- Faster feedback (run only what you need)
- Debugging specific failures
- Parallel execution on multiple machines

### Q: When should I use test execution scripts vs local CI scripts?

**A:**
- **Local CI scripts** (`scripts/local-ci/`): Comprehensive CI/CD pipeline including build, test, lint, security
- **Test execution scripts** (`scripts/testing/`): Focused test execution with timing and reporting

**Use local CI scripts when:**
- You want complete CI/CD pipeline validation
- You need build + test + lint + security together
- You're preparing for PR submission

**Use test execution scripts when:**
- You want focused test execution
- You need timing and performance metrics
- You're doing rapid test iteration
- You want to run specific test categories (smoke, regression, coverage)

**Example workflow:**
```powershell
# Rapid iteration - use smoke tests (fast)
.\scripts\testing\run-smoke-tests.ps1

# Before commit - use regression tests (comprehensive)
.\scripts\testing\run-regression-tests.ps1

# Before PR - use full local CI (complete validation)
.\scripts\local-ci\run-all.ps1
```

### Q: Can I run scripts in parallel?

**A:** Yes! They operate independently:
```powershell
# Terminal 1: Build
.\scripts\local-ci\build.ps1

# Terminal 2: Test
.\scripts\local-ci\test.ps1 -SkipInstrumented

# Terminal 3: Lint
.\scripts\local-ci\lint.ps1
```

### Q: How do I add custom build flavors?

**A:**
1. Edit `simpleGame/app/build.gradle.kts`
2. Add new product flavor:
```kotlin
productFlavors {
    create("yourflavor") {
        dimension = "distribution"
    }
}
```
3. Use with scripts:
```powershell
.\scripts\local-ci\build.ps1 -Flavor yourflavor
```

### Q: Why does the pre-commit hook only run unit tests?

**A:** For speed! Pre-commit hooks should be fast. Running all tests (including instrumented) would slow down commits too much.

### Q: Can I bypass the pre-commit hook?

**A:** Yes, if needed:
```bash
git commit --no-verify -m "WIP: work in progress"
```

### Q: Where can I find more help?

**A:**
- Check `task_plan.md` for implementation details
- Check `findings.md` for technical analysis
- Check `progress.md` for session history
- Review script source code for inline comments

---

## Best Practices

### Development Workflow

1. **Start Local:** Run `run-all` before pushing
2. **Fix Fast:** Use individual scripts for faster feedback
3. **Pre-Commit:** Install hook to catch issues early
4. **Review Coverage:** Aim for 95%+ before PR
5. **Security First:** Run security scan weekly

### Performance Tips

- Use `--no-daemon` flag for cleaner builds
- Skip instrumented tests during rapid iteration
- Run individual scripts instead of `run-all`
- Use Gradle build cache (enabled by default)

### CI/CD Integration

These scripts complement GitHub Actions:
- **Local:** Fast feedback, development validation
- **CI:** Cross-platform checks, deployment, PR automation

---

## Exit Codes

| Code | Meaning | Phase |
|------|---------|-------|
| 0 | Success | All phases passed |
| 1 | Build Failed | Build |
| 2 | Tests Failed | Test |
| 3 | Lint Failed | Lint |
| 4 | Coverage Below Minimum | Coverage |
| 5 | Security Vulnerabilities | Security |

---

## Contributing

### Adding New Scripts

1. Create in `scripts/local-ci/`
2. Add both `.ps1` and `.sh` versions
3. Make `.sh` executable: `chmod +x script.sh`
4. Update this documentation
5. Update `task_plan.md`

### Reporting Issues

When reporting issues, include:
- Script name and version
- Operating system and version
- Java version (`java -version`)
- Full error message
- Steps to reproduce

---

## License

Same as the Gravity Well project.

---

**Last Updated:** 2025-02-07
**Version:** 1.0.0
**Phases Complete:** 8 of 10 (80%)

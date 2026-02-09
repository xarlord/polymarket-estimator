# Jenkins CI/CD Integration Guide

**Project:** Gravity Well
**Last Updated:** 2026-02-09
**Jenkins Version:** Multi-Agent with 3 agents
**Coverage Target:** 95% (enforced)

---

## Table of Contents

1. [Overview](#overview)
2. [Jenkins Architecture](#jenkins-architecture)
3. [Pipeline Stages](#pipeline-stages)
4. [Access Information](#access-information)
5. [Running Builds](#running-builds)
6. [Quality Gates](#quality-gates)
7. [Troubleshooting](#troubleshooting)

---

## Overview

Gravity Well uses **Jenkins Multi-Agent** CI/CD pipeline with 8 stages for automated building, testing, and quality assurance.

### Key Features

- **3 Jenkins Agents:** agent-build, agent-test, agent-util
- **6 Total Executors:** 2 per agent
- **8 Pipeline Stages:** From checkout to self-healing
- **95% Coverage Target:** Enforced via quality gates
- **Parallel Execution:** Stages run in parallel where possible

---

## Jenkins Architecture

### Agent Configuration

| Agent | Label | Executors | Purpose |
|-------|-------|-----------|---------|
| **agent-build** | android build | 2 | Build APKs |
| **agent-test** | android test | 2 | Run tests (unit, instrumented) |
| **agent-util** | android util | 2 | Quality checks (lint, format) |

### Platform Details

- **Jenkins:** http://localhost:8080
- **Grafana:** http://localhost:3001 (admin/admin)
- **Prometheus:** http://localhost:9090

### Remote Access (Tailscale)

- **MagicDNS:** pepe-pc.tail5e0de4.ts.net
- **Jenkins:** http://pepe-pc.tail5e0de4.ts.net:8080
- **Grafana:** http://pepe-pc.tail5e0de4.ts.net:3001

---

## Pipeline Stages

### Stage 1: Pre-Flight Checks ✈️

**Agent:** agent-util
**Purpose:** Validate environment and tools

**Checks:**
- Java version (requires Java 17)
- Gradle wrapper availability
- Environment configuration

**Output:** Environment validation passed ✓

---

### Stage 2: Checkout 📥

**Agent:** agent-util
**Purpose:** Retrieve source code

**Actions:**
- Checkout from SCM
- Display commit information
- Show branch name

**Output:** Source code ready ✓

---

### Stage 3: Security Scan 🔒

**Agent:** agent-util
**Purpose:** Security and vulnerability scanning

**Scans:**
- Secret scanning (source files)
- Vulnerability scanning (Trivy, if available)
- Blocks on critical findings

**Output:** Security scan passed ✓

---

### Stage 4: Build APK 🔨

**Agent:** agent-build
**Purpose:** Compile Android APK

**Actions:**
- Clean previous builds
- Build Standard Debug APK
- Archive APK artifacts

**Output:** `simpleGame/app/build/outputs/apk/**/*.apk`

---

### Stage 5: Test Execution 🧪

**Agent:** agent-test
**Purpose:** Run unit tests

**Actions:**
- Execute unit tests
- Publish test results (JUnit XML)
- Display test pass/fail count

**Output:** Test results and coverage data

**Quality Gate:** All tests MUST pass ✓

---

### Stage 6: Android Lint 🔍

**Agent:** agent-util
**Purpose:** Static code analysis

**Actions:**
- Run Android lint checks
- Publish lint results
- Check for code quality issues

**Output:** Lint analysis report

**Quality Gate:** Lint errors block builds ✓

---

### Stage 7: Quality Gates 🚪

**Agent:** agent-test
**Purpose:** Enforce quality standards

**Checks:**
- Unit tests passed (from Stage 5)
- Code coverage ≥ 95%
- Lint checks passed (from Stage 6)
- Security scan passed (from Stage 3)

**Output:** Quality gates verified ✓

**Coverage Threshold:** 95% enforced - blocks build if below

---

### Stage 8: Self-Healing 🔄

**Agent:** agent-util
**Purpose:** Cleanup and preparation

**Actions:**
- Clean build artifacts
- Clean workspace
- Prepare for next build

**Output:** Clean workspace ✓

---

## Access Information

### Local Access

**Jenkins Dashboard:**
```
http://localhost:8080
```

**Grafana Monitoring:**
```
http://localhost:3001
Credentials: admin/admin
```

**Prometheus Metrics:**
```
http://localhost:9090
```

### Remote Access (Tailscale)

**Jenkins:**
```
http://pepe-pc.tail5e0de4.ts.net:8080
```

**Grafana:**
```
http://pepe-pc.tail5e0de4.ts.net:3001
```

### Quick Check Commands

```bash
# Check Jenkins status
docker ps | grep jenkins

# Check agents
docker ps | grep jenkins-agent

# Restart agents (if needed)
cd C:\Users\plner\jenkins
docker-compose restart

# Check monitoring stack
docker ps | grep prometheus
```

---

## Running Builds

### Triggering Builds Manually

1. **Via Jenkins Web UI:**
   - Open http://localhost:8080
   - Select "Gravity Well" job
   - Click "Build Now"

2. **Via Webhook (Recommended):**
   - Push to GitHub triggers build automatically
   - Configure webhook in repository settings

### Build Parameters

The pipeline supports the following environment variables:

| Variable | Default | Description |
|----------|---------|-------------|
| `APP_NAME` | GravityWell | Application name |
| `JAVA_VERSION` | 17 | Java version required |
| `COVERAGE_TARGET` | 0.95 | Minimum coverage (95%) |
| `BUILD_VARIANT` | standard | Build flavor |

### Build Timeline

**Expected Duration:** 15-30 minutes

| Stage | Duration | Agent |
|-------|----------|-------|
| Pre-Flight Checks | ~1 min | agent-util |
| Checkout | ~1 min | agent-util |
| Security Scan | ~2 min | agent-util |
| Build APK | ~5 min | agent-build |
| Test Execution | ~8 min | agent-test |
| Android Lint | ~2 min | agent-util |
| Quality Gates | ~1 min | agent-test |
| Self-Healing | ~1 min | agent-util |

---

## Quality Gates

### Must Pass

✅ **Unit Tests**
- All unit tests must pass
- Failures block the build

✅ **Code Coverage**
- Minimum: 95% enforced
- Blocks build if below target
- View report: `simpleGame/app/build/reports/jacoco/test/html/index.html`

✅ **Android Lint**
- Lint errors block builds
- Warnings are reported but don't block

✅ **Security Scan**
- Critical findings block builds
- Secret scanning enforced

### Enforcement

All quality gates are enforced in Stage 7. The build will **FAIL** if:
- Any unit test fails
- Coverage < 95%
- Lint errors present
- Critical security findings

---

## Troubleshooting

### Build Stuck in Queue

**Symptoms:** Build queued but not starting

**Solutions:**
```bash
# Check if agents are connected
docker ps | grep jenkins-agent

# Restart agents
cd C:\Users\plner\jenkins
docker-compose restart

# Check agent logs
docker logs jenkins-agent-build
docker logs jenkins-agent-test
docker logs jenkins-agent-util
```

---

### Agent Not Connecting

**Symptoms:** Agent shows as offline/disconnected

**Solutions:**
```bash
# Verify agent secret
echo $JENKINS_AGENT_SECRET

# Check agent logs
docker logs jenkins-agent-build

# Restart agent
docker restart jenkins-agent-build
```

---

### Coverage Below 95%

**Symptoms:** Quality gate fails due to low coverage

**Solutions:**
```bash
# View coverage report
start simpleGame\app\build\reports\jacoco\test\html\index.html

# Find untested code
# Report shows red (uncovered) areas

# Add tests for uncovered code
# Re-run build
```

---

### Remote Access Not Working

**Symptoms:** Cannot access Jenkins via Tailscale

**Solutions:**
```bash
# Check Tailscale status
tailscale status

# Restart Tailscale (Windows)
net stop tailscale && net start tailscale

# Check MagicDNS
tailscale status | grep MagicDNS
```

---

## Pipeline Scripts

### Existing Scripts (from AGENT_CONTEXT.txt)

Located in `pipeline-utils/scripts/`:

| Script | Purpose |
|--------|---------|
| `orchestrate-release.sh` | Full release automation |
| `auto-cleanup.sh` | Repository cleanup |
| `auto-triage-issues.sh` | Issue classification |
| `bump-version.sh` | Semantic versioning |
| `generate-changelog.sh` | Changelog generation |
| `sign-apk.sh` | APK signing |
| `create-github-release.sh` | GitHub release |
| `deploy-play-store.sh` | Play Store deployment |
| `pre-commit-*.sh` | Pre-commit hooks |

### Using Scripts

```bash
# Run full release automation
bash pipeline-utils/scripts/orchestrate-release.sh

# Cleanup repository
bash pipeline-utils/scripts/auto-cleanup.sh --dry-run

# Triage GitHub issues
bash pipeline-utils/scripts/auto-triage-issues.sh
```

---

## Monitoring

### Grafana Dashboards

**Location:** `jenkins/monitoring/grafana/dashboards/`

Available dashboards (6 total):
- Build Performance
- Test Results
- Coverage Trends
- Agent Utilization
- Pipeline Duration
- Quality Gates

### Prometheus Alerts

**Location:** `jenkins/monitoring/prometheus/alerts/`

Alert rules configured for:
- Build failures
- Test failures
- Low coverage
- Agent disconnection
- High build duration

---

## Common Commands

### Build & Test

```bash
cd simpleGame

# Unit tests
./gradlew test

# Release APK
./gradlew assembleRelease

# Coverage report
./gradlew jacocoTestReport

# Lint check
./gradlew lint
```

### Automation

```bash
# Full release automation
bash pipeline-utils/scripts/orchestrate-release.sh

# Cleanup (dry-run)
bash pipeline-utils/scripts/auto-cleanup.sh --dry-run

# Auto-triage issues
bash pipeline-utils/scripts/auto-triage-issues.sh
```

### Monitoring

```bash
# Check Jenkins status
docker ps | grep jenkins

# Check monitoring stack
docker ps | grep prometheus

# Check Tailscale
tailscale status
```

---

## Related Documentation

**Main Documentation (C:\Users\plner\jenkins\):**
- `PROJECT_AGENT_DESCRIPTION.md` - Detailed agent configuration
- `AUTOMATION_GUIDE.md` - Complete automation reference
- `REMOTE_ACCESS_GUIDE.md` - Tailscale remote access
- `TAILSCALE_CONFIG.md` - Tailscale configuration
- `FULLY_DEPLOYED.md` - Implementation summary
- `TAILSCALE_SETUP_COMPLETE.md` - Final status

**Project Documentation:**
- `TESTING.md` - Testing guide
- `TEST_STANDARDS.md` - Testing standards
- `TEST_COVERAGE.md` - Coverage goals
- `COVERAGE_GAPS.md` - Coverage analysis

---

## Quick Reference

| Item | Value |
|------|-------|
| **Platform** | Jenkins Multi-Agent |
| **Agents** | 3 (build, test, util) |
| **Executors** | 6 (2 per agent) |
| **Stages** | 8 |
| **Coverage Target** | 95% (enforced) |
| **Automation Scripts** | 67 |
| **Grafana Dashboards** | 6 |
| **Prometheus Alerts** | 6 |
| **Local Jenkins** | http://localhost:8080 |
| **Remote Jenkins** | http://pepe-pc.tail5e0de4.ts.net:8080 |

---

**Last Updated:** 2026-02-09
**Maintained By:** Development Team

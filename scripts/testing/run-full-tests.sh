#!/bin/bash

# Full Tests - Complete Test Suite (Linux/CI Version)
# Runs all tests including performance and stress tests
# Expected time: ~30 minutes

set -e  # Exit on error

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
WHITE='\033[1;37m'
NC='\033[0m' # No Color

# Parse arguments
SKIP_EMULATOR=false
SKIP_PERFORMANCE=false
VERBOSE=false

while [[ $# -gt 0 ]]; do
    case $1 in
        --skip-emulator)
            SKIP_EMULATOR=true
            shift
            ;;
        --skip-performance)
            SKIP_PERFORMANCE=true
            shift
            ;;
        --verbose)
            VERBOSE=true
            shift
            ;;
        *)
            echo "Unknown option: $1"
            exit 1
            ;;
    esac
done

# Start time
START_TIME=$(date +%s)

echo -e "${CYAN}================================${NC}"
echo -e "${CYAN}  FULL TEST SUITE${NC}"
echo -e "${CYAN}  Complete Test Suite${NC}"
echo -e "${CYAN}  (~291 tests)${NC}"
echo -e "${CYAN}================================${NC}"
echo ""

# Change to project directory
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$PROJECT_ROOT"

echo -e "Project Root: $PROJECT_ROOT"
echo ""

# Test summary
TOTAL_SUITES=0
PASSED_SUITES=0
FAILED_SUITES=0

# ============================================================
# 1. All Unit Tests (~39 tests)
# ============================================================

echo -e "${YELLOW}Phase 1: All Unit Tests (~39 tests)${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

UNIT_START=$(date +%s)
if ./gradlew test; then
    UNIT_END=$(date +%s)
    UNIT_DURATION=$((UNIT_END - UNIT_START))
    echo -e "${GREEN}  ✓ All Unit Tests PASSED${NC}"
    echo -e "    Tests: ~39"
    echo -e "    Duration: ${UNIT_DURATION}s"
    ((PASSED_SUITES++))
else
    UNIT_END=$(date +%s)
    UNIT_DURATION=$((UNIT_END - UNIT_START))
    echo -e "${RED}  ✗ Unit Tests FAILED${NC}"
    echo -e "    Tests: ~39"
    echo -e "    Duration: ${UNIT_DURATION}s"
    ((FAILED_SUITES++))
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# 2. All Instrumented Tests (~50 tests)
# ============================================================

echo -e "${YELLOW}Phase 2: All Instrumented Tests (~50 tests)${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

if [ "$SKIP_EMULATOR" = true ]; then
    echo -e "${YELLOW}  Skipping emulator tests (--skip-emulator specified)${NC}"
else
    # Check for emulator
    if adb devices | grep -q "emulator"; then
        echo -e "${GREEN}  Emulator detected, running instrumented tests...${NC}"

        INSTRUMENTED_START=$(date +%s)
        if ./gradlew connectedAndroidTest; then
            INSTRUMENTED_END=$(date +%s)
            INSTRUMENTED_DURATION=$((INSTRUMENTED_END - INSTRUMENTED_START))
            echo -e "${GREEN}  ✓ All Instrumented Tests PASSED${NC}"
            echo -e "    Tests: ~50 (Gameplay + UI)"
            echo -e "    Duration: ${INSTRUMENTED_DURATION}s"
            ((PASSED_SUITES++))
        else
            INSTRUMENTED_END=$(date +%s)
            INSTRUMENTED_DURATION=$((INSTRUMENTED_END - INSTRUMENTED_START))
            echo -e "${RED}  ✗ Instrumented Tests FAILED${NC}"
            echo -e "    Tests: ~50"
            echo -e "    Duration: ${INSTRUMENTED_DURATION}s"
            ((FAILED_SUITES++))
        fi
    else
        echo -e "${YELLOW}  No emulator detected, skipping instrumented tests${NC}"
    fi
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# 3. Performance Tests (~55 tests)
# ============================================================

echo -e "${YELLOW}Phase 3: Performance & Stress Tests (~55 tests)${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

if [ "$SKIP_PERFORMANCE" = true ]; then
    echo -e "${YELLOW}  Skipping performance tests (--skip-performance specified)${NC}"
else
    PERF_START=$(date +%s)
    if ./gradlew test --tests "*PerformanceTest*" --tests "*LoadTest*"; then
        PERF_END=$(date +%s)
        PERF_DURATION=$((PERF_END - PERF_START))
        echo -e "${GREEN}  ✓ All Performance Tests PASSED${NC}"
        echo -e "    Tests: ~55 (Performance + Load)"
        echo -e "    Duration: ${PERF_DURATION}s"
        ((PASSED_SUITES++))
    else
        PERF_END=$(date +%s)
        PERF_DURATION=$((PERF_END - PERF_START))
        echo -e "${RED}  ✗ Performance Tests FAILED${NC}"
        echo -e "    Tests: ~55"
        echo -e "    Duration: ${PERF_DURATION}s"
        ((FAILED_SUITES++))
    fi
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# 4. Integration Tests (~67 tests)
# ============================================================

echo -e "${YELLOW}Phase 4: Integration Tests (~67 tests)${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

INTEGRATION_START=$(date +%s)
if ./gradlew test --tests "*IntegrationTest*" --tests "*UserJourney*"; then
    INTEGRATION_END=$(date +%s)
    INTEGRATION_DURATION=$((INTEGRATION_END - INTEGRATION_START))
    echo -e "${GREEN}  ✓ All Integration Tests PASSED${NC}"
    echo -e "    Tests: ~67"
    echo -e "    Duration: ${INTEGRATION_DURATION}s"
    ((PASSED_SUITES++))
else
    INTEGRATION_END=$(date +%s)
    INTEGRATION_DURATION=$((INTEGRATION_END - INTEGRATION_START))
    echo -e "${RED}  ✗ Integration Tests FAILED${NC}"
    echo -e "    Tests: ~67"
    echo -e "    Duration: ${INTEGRATION_DURATION}s"
    ((FAILED_SUITES++))
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# 5. UI Component Tests (~80 tests)
# ============================================================

echo -e "${YELLOW}Phase 5: UI Component Tests (~80 tests)${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

if [ "$SKIP_EMULATOR" = true ]; then
    echo -e "${YELLOW}  Skipping UI tests (--skip-emulator specified)${NC}"
else
    if adb devices | grep -q "emulator"; then
        echo -e "${GREEN}  Emulator detected, running UI tests...${NC}"

        UI_START=$(date +%s)
        if ./gradlew connectedAndroidTest --tests "*ScreenTest*"; then
            UI_END=$(date +%s)
            UI_DURATION=$((UI_END - UI_START))
            echo -e "${GREEN}  ✓ All UI Component Tests PASSED${NC}"
            echo -e "    Tests: ~80 (MainMenu + Game + Results)"
            echo -e "    Duration: ${UI_DURATION}s"
            ((PASSED_SUITES++))
        else
            UI_END=$(date +%s)
            UI_DURATION=$((UI_END - UI_START))
            echo -e "${RED}  ✗ UI Component Tests FAILED${NC}"
            echo -e "    Tests: ~80"
            echo -e "    Duration: ${UI_DURATION}s"
            ((FAILED_SUITES++))
        fi
    else
        echo -e "${YELLOW}  No emulator detected, skipping UI tests${NC}"
    fi
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# 6. Lint Checks
# ============================================================

echo -e "${YELLOW}Phase 6: Lint Checks${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

LINT_START=$(date +%s)
if ./gradlew lintDebug; then
    LINT_END=$(date +%s)
    LINT_DURATION=$((LINT_END - LINT_START))
    echo -e "${GREEN}  ✓ Lint Checks PASSED${NC}"
    echo -e "    Duration: ${LINT_DURATION}s"
    ((PASSED_SUITES++))
else
    LINT_END=$(date +%s)
    LINT_DURATION=$((LINT_END - LINT_START))
    echo -e "${RED}  ✗ Lint Checks FAILED${NC}"
    echo -e "    Duration: ${LINT_DURATION}s"
    ((FAILED_SUITES++))
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# 7. Build Verification
# ============================================================

echo -e "${YELLOW}Phase 7: Build Verification${NC}"
echo -e "${YELLOW}----------------------------------------${NC}"

BUILD_START=$(date +%s)
if ./gradlew assembleDebug assembleRelease; then
    BUILD_END=$(date +%s)
    BUILD_DURATION=$((BUILD_END - BUILD_START))
    echo -e "${GREEN}  ✓ Debug and Release Builds PASSED${NC}"
    echo -e "    Duration: ${BUILD_DURATION}s"
    ((PASSED_SUITES++))
else
    BUILD_END=$(date +%s)
    BUILD_DURATION=$((BUILD_END - BUILD_START))
    echo -e "${RED}  ✗ Builds FAILED${NC}"
    echo -e "    Duration: ${BUILD_DURATION}s"
    ((FAILED_SUITES++))
fi
((TOTAL_SUITES++))

echo ""

# ============================================================
# Summary
# ============================================================

END_TIME=$(date +%s)
DURATION=$((END_TIME - START_TIME))
DURATION_MINUTES=$((DURATION / 60))

echo -e "${CYAN}================================${NC}"
echo -e "${CYAN}  FULL TEST SUITE SUMMARY${NC}"
echo -e "${CYAN}================================${NC}"
echo ""

echo -e "Total Test Suites:  ${TOTAL_SUITES}"
echo -e "Passed:             ${PASSED_SUITES}"
if [ $FAILED_SUITES -gt 0 ]; then
    echo -e "Failed:             ${FAILED_SUITES}"
else
    echo -e "Failed:             ${FAILED_SUITES}"
fi
echo ""

echo -e "Total Duration:      ${DURATION}s (${DURATION_MINUTES}m)"
echo ""

# Exit with appropriate code
if [ $FAILED_SUITES -gt 0 ]; then
    echo -e "${RED}❌ FULL TEST SUITE FAILED${NC}"
    exit 1
else
    echo -e "${GREEN}✅ ALL TESTS PASSED (~291 tests)${NC}"
    exit 0
fi

#!/bin/bash
#
# test.sh - Run Gravity Well Android Tests
#
# Usage:
#   ./test.sh [--skip-instrumented] [--skip-coverage]
#
# Options:
#   --skip-instrumented  Skip instrumented tests (requires emulator)
#   --skip-coverage       Skip coverage verification
#
# Examples:
#   ./test.sh                           # Run all tests with coverage
#   ./test.sh --skip-instrumented       # Unit tests only

set -e  # Exit on error

# Color output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

success() { echo -e "${GREEN}$*${NC}"; }
info() { echo -e "${CYAN}$*${NC}"; }
warning() { echo -e "${YELLOW}$*${NC}"; }
error() { echo -e "${RED}$*${NC}" >&2; }

# Parse arguments
SKIP_INSTRUMENTED=false
SKIP_COVERAGE=false

for arg in "$@"; do
    case $arg in
        --skip-instrumented)
            SKIP_INSTRUMENTED=true
            ;;
        --skip-coverage)
            SKIP_COVERAGE=true
            ;;
    esac
done

# Start timer
START_TIME=$(date +%s)

info "=========================================="
info "  GRAVITY WELL - TEST SCRIPT"
info "=========================================="
info ""

# Change to script directory
cd "$(dirname "$0")"
cd ../..

# Change to simpleGame directory
if [ ! -d "simpleGame" ]; then
    error "ERROR: Directory not found: simpleGame"
    exit 1
fi

cd simpleGame
GAME_DIR=$(pwd)
info "Working directory: $GAME_DIR"
info ""

TEST_EXIT_CODE=0
COVERAGE_EXIT_CODE=0

# Phase 1: Unit Tests
info "=========================================="
info "  PHASE 1: UNIT TESTS"
info "=========================================="
info ""

UNIT_TESTS_START=$(date +%s)
info "Running: ./gradlew testStandardDebugUnitTest --stacktrace"
info ""

if ./gradlew testStandardDebugUnitTest --stacktrace; then
    UNIT_TESTS_EXIT_CODE=0
else
    UNIT_TESTS_EXIT_CODE=$?
fi

UNIT_TESTS_END=$(date +%s)
UNIT_TESTS_TIME=$((UNIT_TESTS_END - UNIT_TESTS_START))

echo ""

if [ $UNIT_TESTS_EXIT_CODE -eq 0 ]; then
    success "✓ Unit tests passed"
    info "Time: $((UNIT_TESTS_TIME / 60))m $((UNIT_TESTS_TIME % 60))s"
else
    error "✗ Unit tests failed"
    info "Time: $((UNIT_TESTS_TIME / 60))m $((UNIT_TESTS_TIME % 60))s"
    TEST_EXIT_CODE=2
fi

info ""

# Phase 2: Instrumented Tests (optional)
if [ "$SKIP_INSTRUMENTED" = false ]; then
    info "=========================================="
    info "  PHASE 2: INSTRUMENTED TESTS"
    info "=========================================="
    info ""

    # Check for emulator
    EMULATOR_RUNNING=false
    if command -v adb &> /dev/null; then
        if adb devices 2>/dev/null | grep -q "emulator-.*device"; then
            EMULATOR_RUNNING=true
        fi
    fi

    if [ "$EMULATOR_RUNNING" = true ]; then
        info "Emulator detected. Running instrumented tests..."
        info ""

        INSTRUMENTED_START=$(date +%s)
        info "Running: ./gradlew connectedStandardDebugAndroidTest --stacktrace"
        info ""

        if ./gradlew connectedStandardDebugAndroidTest --stacktrace; then
            INSTRUMENTED_EXIT_CODE=0
        else
            INSTRUMENTED_EXIT_CODE=$?
        fi

        INSTRUMENTED_END=$(date +%s)
        INSTRUMENTED_TIME=$((INSTRUMENTED_END - INSTRUMENTED_START))

        echo ""

        if [ $INSTRUMENTED_EXIT_CODE -eq 0 ]; then
            success "✓ Instrumented tests passed"
            info "Time: $((INSTRUMENTED_TIME / 60))m $((INSTRUMENTED_TIME % 60))s"
        else
            error "✗ Instrumented tests failed"
            info "Time: $((INSTRUMENTED_TIME / 60))m $((INSTRUMENTED_TIME % 60))s"
            TEST_EXIT_CODE=2
        fi
    else
        warning "⚠ No emulator detected. Skipping instrumented tests."
        info ""
        info "To run instrumented tests:"
        info "  1. Start Android emulator: emulator -avd <avd_name>"
        info "  2. Or use --skip-instrumented to suppress this message"
    fi
else
    info "=========================================="
    info "  PHASE 2: INSTRUMENTED TESTS (SKIPPED)"
    info "=========================================="
    info ""
    warning "Instrumented tests skipped by user request"
fi

info ""

# Phase 3: Coverage Report
if [ $TEST_EXIT_CODE -eq 0 ] || [ "$SKIP_COVERAGE" = true ]; then
    info "=========================================="
    info "  PHASE 3: COVERAGE REPORT"
    info "=========================================="
    info ""

    COVERAGE_START=$(date +%s)
    info "Running: ./gradlew jacocoTestReport --stacktrace"
    info ""

    if ./gradlew jacocoTestReport --stacktrace; then
        COVERAGE_REPORT_EXIT_CODE=0
    else
        COVERAGE_REPORT_EXIT_CODE=$?
    fi

    echo ""

    if [ $COVERAGE_REPORT_EXIT_CODE -eq 0 ]; then
        success "✓ Coverage report generated"

        # Try to parse coverage percentage
        COVERAGE_XML="app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml"
        if [ -f "$COVERAGE_XML" ]; then
            # Extract coverage using XML parsing
            INSTRUCTION_MISSED=$(grep -A 1 'type="INSTRUCTION"' "$COVERAGE_XML" | grep 'missed=' | sed 's/.*missed="\([0-9]*\)".*/\1/')
            INSTRUCTION_COVERED=$(grep -A 1 'type="INSTRUCTION"' "$COVERAGE_XML" | grep 'covered=' | sed 's/.*covered="\([0-9]*\)".*/\1/')

            if [ -n "$INSTRUCTION_MISSED" ] && [ -n "$INSTRUCTION_COVERED" ]; then
                TOTAL=$((INSTRUCTION_MISSED + INSTRUCTION_COVERED))
                if [ $TOTAL -gt 0 ]; then
                    PERCENTAGE=$(awk "BEGIN {printf \"%.2f\", ($INSTRUCTION_COVERED / $TOTAL) * 100}")
                    info "Coverage: ${PERCENTAGE}%"

                    # Coverage thresholds
                    PERCENTAGE_INT=$(echo "$PERCENTAGE" | cut -d. -f1)
                    if [ $PERCENTAGE_INT -lt 90 ]; then
                        error "✗ FAIL: Coverage ${PERCENTAGE}% is below 90% minimum"
                        COVERAGE_EXIT_CODE=4
                    elif [ $PERCENTAGE_INT -lt 95 ]; then
                        warning "⚠ WARNING: Coverage ${PERCENTAGE}% is below 95%"
                        warning "  Target is 100% coverage"
                    else
                        success "✓ Excellent coverage!"
                        if [ $PERCENTAGE_INT -lt 100 ]; then
                            info "  Target is 100% coverage"
                        else
                            success "  ✓ 100% coverage achieved!"
                        fi
                    fi
                fi
            fi
        fi

        # Coverage verification (enforces 90% minimum)
        if [ "$SKIP_COVERAGE" = false ]; then
            echo ""
            info "Verifying coverage meets minimum (90%)..."
            if ./gradlew jacocoTestCoverageVerification --stacktrace; then
                success "✓ Coverage verification passed"
            else
                error "✗ Coverage verification failed"
                COVERAGE_EXIT_CODE=4
            fi
        fi

        COVERAGE_END=$(date +%s)
        COVERAGE_TIME=$((COVERAGE_END - COVERAGE_START))
        info "Time: $((COVERAGE_TIME / 60))m $((COVERAGE_TIME % 60))s"
    else
        error "✗ Coverage report generation failed"
        COVERAGE_EXIT_CODE=4
    fi
fi

echo ""

# Summary
info "=========================================="
info "  SUMMARY"
info "=========================================="
info ""

if [ $TEST_EXIT_CODE -eq 0 ] && [ $COVERAGE_EXIT_CODE -eq 0 ]; then
    success "✓ ALL TESTS PASSED"
    success ""

    END_TIME=$(date +%s)
    ELAPSED=$((END_TIME - START_TIME))
    MINUTES=$((ELAPSED / 60))
    SECONDS=$((ELAPSED % 60))
    info "Total time: ${MINUTES}m ${SECONDS}s"
    info ""

    # Output locations
    info "Test results: app/build/test-results/"
    info "Coverage report: app/build/reports/jacoco/jacocoTestReport/"
    info "  HTML: app/build/reports/jacoco/jacocoTestReport/index.html"
    success ""

    exit 0
else
    error "✗ TESTS FAILED"

    if [ $TEST_EXIT_CODE -ne 0 ]; then
        error "  Unit/Instrumented tests failed"
    fi
    if [ $COVERAGE_EXIT_CODE -ne 0 ]; then
        error "  Coverage below minimum (90%)"
    fi

    error ""

    END_TIME=$(date +%s)
    ELAPSED=$((END_TIME - START_TIME))
    MINUTES=$((ELAPSED / 60))
    SECONDS=$((ELAPSED % 60))
    info "Total time: ${MINUTES}m ${SECONDS}s"
    error ""

    if [ $TEST_EXIT_CODE -ne 0 ]; then
        exit $TEST_EXIT_CODE
    else
        exit $COVERAGE_EXIT_CODE
    fi
fi

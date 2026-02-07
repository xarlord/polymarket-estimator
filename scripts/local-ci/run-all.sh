#!/bin/bash
#
# run-all.sh - Run Complete Local CI Pipeline
#
# Usage:
#   ./run-all.sh [flavor] [build_type] [options]
#
# Arguments:
#   flavor      Build flavor: standard (default) or amazon
#   build_type  Build type: debug (default) or release
#
# Options:
#   --skip-instrumented  Skip instrumented tests (requires emulator)
#   --skip-security      Skip security scan
#
# Examples:
#   ./run-all.sh                               # Run complete CI pipeline
#   ./run-all.sh amazon debug --skip-instrumented  # Amazon flavor, skip instrumented tests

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
FLAVOR=${1:-standard}
BUILD_TYPE=${2:-debug}
SKIP_INSTRUMENTED=false
SKIP_SECURITY=false

for arg in "$@"; do
    case $arg in
        --skip-instrumented)
            SKIP_INSTRUMENTED=true
            ;;
        --skip-security)
            SKIP_SECURITY=true
            ;;
    esac
done

# Validate flavor
if [[ "$FLAVOR" != "standard" && "$FLAVOR" != "amazon" ]]; then
    error "ERROR: Invalid flavor '$FLAVOR'. Must be 'standard' or 'amazon'."
    exit 1
fi

# Validate build type
if [[ "$BUILD_TYPE" != "debug" && "$BUILD_TYPE" != "release" ]]; then
    error "ERROR: Invalid build type '$BUILD_TYPE'. Must be 'debug' or 'release'."
    exit 1
fi

# Start timer
START_TIME=$(date +%s)

# Change to script directory
cd "$(dirname "$0")"
SCRIPT_DIR=$(pwd)

info "=========================================="
info "  GRAVITY WELL - COMPLETE CI PIPELINE"
info "=========================================="
info ""
info "Flavor:     $FLAVOR"
info "Build Type: $BUILD_TYPE"
info ""

# Track results
RESULTS=()
OVERALL_EXIT_CODE=0

# Phase 1: Build
info "=========================================="
info "  PHASE 1: BUILD"
info "=========================================="
info ""

BUILD_START=$(date +%s)

if ./build.sh "$FLAVOR" "$BUILD_TYPE"; then
    BUILD_EXIT_CODE=0
else
    BUILD_EXIT_CODE=$?
fi

BUILD_END=$(date +%s)
BUILD_TIME=$((BUILD_END - BUILD_START))

if [ $BUILD_EXIT_CODE -eq 0 ]; then
    RESULTS+=("Build:✓ PASSED:$((BUILD_TIME / 60))m $((BUILD_TIME % 60))s:0")
    success "✓ PHASE 1 PASSED"
else
    RESULTS+=("Build:✗ FAILED:$((BUILD_TIME / 60))m $((BUILD_TIME % 60))s:$BUILD_EXIT_CODE")
    error "✗ PHASE 1 FAILED"
    OVERALL_EXIT_CODE=1
fi

echo ""
echo ""

# Phase 2: Test (only if build passed)
if [ $OVERALL_EXIT_CODE -eq 0 ]; then
    info "=========================================="
    info "  PHASE 2: TEST"
    info "=========================================="
    info ""

    TEST_START=$(date +%s)

    TEST_ARGS=()
    if [ "$SKIP_INSTRUMENTED" = true ]; then
        TEST_ARGS+=("--skip-instrumented")
    fi

    if ./test.sh "${TEST_ARGS[@]}"; then
        TEST_EXIT_CODE=0
    else
        TEST_EXIT_CODE=$?
    fi

    TEST_END=$(date +%s)
    TEST_TIME=$((TEST_END - TEST_START))

    if [ $TEST_EXIT_CODE -eq 0 ]; then
        RESULTS+=("Test:✓ PASSED:$((TEST_TIME / 60))m $((TEST_TIME % 60))s:0")
        success "✓ PHASE 2 PASSED"
    else
        RESULTS+=("Test:✗ FAILED:$((TEST_TIME / 60))m $((TEST_TIME % 60))s:$TEST_EXIT_CODE")
        error "✗ PHASE 2 FAILED"
        OVERALL_EXIT_CODE=$TEST_EXIT_CODE
    fi

    echo ""
    echo ""
fi

# Phase 3: Lint (only if previous phases passed)
if [ $OVERALL_EXIT_CODE -eq 0 ]; then
    info "=========================================="
    info "  PHASE 3: LINT"
    info "=========================================="
    info ""

    LINT_START=$(date +%s)

    if ./lint.sh "$FLAVOR"; then
        LINT_EXIT_CODE=0
    else
        LINT_EXIT_CODE=$?
    fi

    LINT_END=$(date +%s)
    LINT_TIME=$((LINT_END - LINT_START))

    if [ $LINT_EXIT_CODE -eq 0 ]; then
        RESULTS+=("Lint:✓ PASSED:$((LINT_TIME / 60))m $((LINT_TIME % 60))s:0")
        success "✓ PHASE 3 PASSED"
    else
        RESULTS+=("Lint:✗ FAILED:$((LINT_TIME / 60))m $((LINT_TIME % 60))s:$LINT_EXIT_CODE")
        error "✗ PHASE 3 FAILED"
        if [ $OVERALL_EXIT_CODE -eq 0 ]; then
            OVERALL_EXIT_CODE=3
        fi
    fi

    echo ""
    echo ""
fi

# Phase 4: Security (only if previous phases passed)
if [ $OVERALL_EXIT_CODE -eq 0 ] && [ "$SKIP_SECURITY" = false ]; then
    info "=========================================="
    info "  PHASE 4: SECURITY"
    info "=========================================="
    info ""

    SECURITY_START=$(date +%s)

    if ./security.sh --auto-install; then
        SECURITY_EXIT_CODE=0
    else
        SECURITY_EXIT_CODE=$?
    fi

    SECURITY_END=$(date +%s)
    SECURITY_TIME=$((SECURITY_END - SECURITY_START))

    if [ $SECURITY_EXIT_CODE -eq 0 ]; then
        RESULTS+=("Security:✓ PASSED:$((SECURITY_TIME / 60))m $((SECURITY_TIME % 60))s:0")
        success "✓ PHASE 4 PASSED"
    else
        RESULTS+=("Security:✗ FAILED:$((SECURITY_TIME / 60))m $((SECURITY_TIME % 60))s:$SECURITY_EXIT_CODE")
        error "✗ PHASE 4 FAILED"
        if [ $OVERALL_EXIT_CODE -eq 0 ]; then
            OVERALL_EXIT_CODE=5
        fi
    fi

    echo ""
    echo ""
fi

# Summary
info "=========================================="
info "  PIPELINE SUMMARY"
info "=========================================="
info ""

# Display results table
printf "%-10s %-12s %-12s %s\n" "Phase" "Status" "Time" "Exit Code"
printf "%-10s %-12s %-12s %s\n" "------" "------------" "------------" "---------"

for result in "${RESULTS[@]}"; do
    IFS=':' read -r phase status time exit_code <<< "$result"
    printf "%-10s %-12s %-12s %s\n" "$phase" "$status" "$time" "$exit_code"
done

echo ""

END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))
MINUTES=$((ELAPSED / 60))
SECONDS=$((ELAPSED % 60))
info "Total time: ${MINUTES}m ${SECONDS}s"
info ""

if [ $OVERALL_EXIT_CODE -eq 0 ]; then
    success "=========================================="
    success "  ✓ ALL PHASES PASSED"
    success "=========================================="
    success ""
    exit 0
else
    error "=========================================="
    error "  ✗ PIPELINE FAILED"
    error "=========================================="
    error ""
    error "Exit code: $OVERALL_EXIT_CODE"
    error ""

    case $OVERALL_EXIT_CODE in
        1) error "Phase: Build" ;;
        2) error "Phase: Test" ;;
        3) error "Phase: Lint" ;;
        4) error "Phase: Coverage" ;;
        5) error "Phase: Security" ;;
    esac

    error ""
    exit $OVERALL_EXIT_CODE
fi

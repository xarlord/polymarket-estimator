#!/bin/bash
#
# pre-commit.sh - Git Pre-Commit Hook - Quick Validation
#
# Fast pre-commit validation: compile + unit tests only.
# Skips instrumented tests, lint, and security for speed.
# Can be bypassed with: git commit --no-verify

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

# Start timer
START_TIME=$(date +%s)

info "=========================================="
info "  PRE-COMMIT VALIDATION"
info "=========================================="
info ""
info "Running quick checks before commit..."
info "(Bypass with: git commit --no-verify)"
info ""

# Change to script directory
cd "$(dirname "$0")"
cd ../..

PROJECT_ROOT=$(pwd)
GAME_DIR="$PROJECT_ROOT/simpleGame"

if [ ! -d "$GAME_DIR" ]; then
    error "ERROR: Directory not found: $GAME_DIR"
    exit 1
fi

cd "$GAME_DIR"

EXIT_CODE=0

# Quick compile check
info "Checking compilation..."
COMPILE_START=$(date +%s)

if ./gradlew assembleStandardDebug --quiet --no-daemon; then
    COMPILE_EXIT_CODE=0
else
    COMPILE_EXIT_CODE=$?
fi

COMPILE_END=$(date +%s)
COMPILE_TIME=$((COMPILE_END - COMPILE_START))

if [ $COMPILE_EXIT_CODE -eq 0 ]; then
    success "✓ Compiles"
    info "  Time: $((COMPILE_TIME / 60))m $((COMPILE_TIME % 60))s"
else
    error "✗ Compilation failed"
    info "  Time: $((COMPILE_TIME / 60))m $((COMPILE_TIME % 60))s"
    EXIT_CODE=1
fi

echo ""

# Quick unit test check
if [ $EXIT_CODE -eq 0 ]; then
    info "Running unit tests..."
    TEST_START=$(date +%s)

    if ./gradlew testStandardDebugUnitTest --quiet --no-daemon; then
        TEST_EXIT_CODE=0
    else
        TEST_EXIT_CODE=$?
    fi

    TEST_END=$(date +%s)
    TEST_TIME=$((TEST_END - TEST_START))

    if [ $TEST_EXIT_CODE -eq 0 ]; then
        success "✓ Unit tests pass"
        info "  Time: $((TEST_TIME / 60))m $((TEST_TIME % 60))s"
    else
        error "✗ Unit tests failed"
        info "  Time: $((TEST_TIME / 60))m $((TEST_TIME % 60))s"
        EXIT_CODE=1
    fi

    echo ""
fi

END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))
MINUTES=$((ELAPSED / 60))
SECONDS=$((ELAPSED % 60))
info "Total time: ${MINUTES}m ${SECONDS}s"
info ""

if [ $EXIT_CODE -eq 0 ]; then
    success "✓ PRE-COMMIT VALIDATION PASSED"
    success ""
    exit 0
else
    error "✗ PRE-COMMIT VALIDATION FAILED"
    error "  Fix errors before committing, or use: git commit --no-verify"
    error ""
    exit 1
fi

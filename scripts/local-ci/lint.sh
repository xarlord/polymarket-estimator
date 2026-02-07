#!/bin/bash
#
# lint.sh - Run Android Lint Checks
#
# Usage:
#   ./lint.sh [flavor]
#
# Arguments:
#   flavor      Build flavor: standard (default) or amazon
#
# Examples:
#   ./lint.sh           # Run lint on standard debug build
#   ./lint.sh amazon    # Run lint on amazon debug build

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

# Default values
FLAVOR=${1:-standard}

# Validate flavor
if [[ "$FLAVOR" != "standard" && "$FLAVOR" != "amazon" ]]; then
    error "ERROR: Invalid flavor '$FLAVOR'. Must be 'standard' or 'amazon'."
    exit 1
fi

# Start timer
START_TIME=$(date +%s)

info "=========================================="
info "  GRAVITY WELL - LINT CHECKS"
info "=========================================="
info ""
info "Flavor: $FLAVOR"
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

# Construct Gradle task name
FLAVOR_CAPITAL=$(echo "$FLAVOR" | sed 's/./\U&/')
GRADLE_TASK="lint${FLAVOR_CAPITAL}Debug"

info "=========================================="
info "  RUNNING LINT"
info "=========================================="
info ""
info "Task: $GRADLE_TASK"
info ""

# Run Gradle lint
LINT_START=$(date +%s)
info "Running: ./gradlew $GRADLE_TASK --stacktrace"
info ""

if ./gradlew "$GRADLE_TASK" --stacktrace; then
    LINT_EXIT_CODE=0
else
    LINT_EXIT_CODE=$?
fi

LINT_END=$(date +%s)
LINT_TIME=$((LINT_END - LINT_START))
echo ""

# Find lint report
LINT_REPORT=$(find app/build/reports -name "lint-results-*.html" 2>/dev/null | head -n 1)

# Display summary
info "=========================================="
info "  LINT RESULTS"
info "=========================================="
info ""

if [ $LINT_EXIT_CODE -eq 0 ]; then
    success "✓ Lint passed (no issues found)"
else
    # Try to parse lint results
    LINT_XML=$(find app/build/reports -name "lint-results-*.xml" 2>/dev/null | head -n 1)

    if [ -n "$LINT_XML" ]; then
        if command -v xmllint &> /dev/null; then
            TOTAL_ISSUES=$(xmllint --xpath "count(//issues/issue)" "$LINT_XML" 2>/dev/null || echo "0")
            ERRORS=$(xmllint --xpath "count(//issues/issue[@severity='Error'])" "$LINT_XML" 2>/dev/null || echo "0")
            WARNINGS=$(xmllint --xpath "count(//issues/issue[@severity='Warning'])" "$LINT_XML" 2>/dev/null || echo "0")

            warning "⚠ Lint found issues:"
            info "  Total:  $TOTAL_ISSUES"
            if [ "$ERRORS" -gt 0 ]; then
                error "  Errors: $ERRORS"
            fi
            if [ "$WARNINGS" -gt 0 ]; then
                warning "  Warnings: $WARNINGS"
            fi
        else
            warning "⚠ Lint found issues (install xmllint for details)"
        fi
    else
        warning "⚠ Lint found issues"
    fi
fi

echo ""
info "Time: $((LINT_TIME / 60))m $((LINT_TIME % 60))s"
info ""

if [ -n "$LINT_REPORT" ]; then
    info "HTML report: $LINT_REPORT"
    echo ""

    # Try to open report in browser
    if command -v xdg-open &> /dev/null; then
        # Linux
        xdg-open "$LINT_REPORT" &> /dev/null &
        info "Report opened in browser"
    elif command -v open &> /dev/null; then
        # macOS
        open "$LINT_REPORT" &> /dev/null &
        info "Report opened in browser"
    else
        info "To view report: $LINT_REPORT"
    fi
fi

echo ""

END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))
MINUTES=$((ELAPSED / 60))
SECONDS=$((ELAPSED % 60))
info "Total time: ${MINUTES}m ${SECONDS}s"
info ""

if [ $LINT_EXIT_CODE -eq 0 ]; then
    success "✓ LINT CHECKS PASSED"
    success ""
    exit 0
else
    warning "⚠ LINT ISSUES FOUND"
    warning "  Review HTML report for details"
    warning ""
    exit 3
fi

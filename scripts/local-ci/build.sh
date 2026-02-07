#!/bin/bash
#
# build.sh - Build Gravity Well Android APK
#
# Usage:
#   ./build.sh [flavor] [build_type] [--no-daemon]
#
# Arguments:
#   flavor      Build flavor: standard (default) or amazon
#   build_type  Build type: debug (default) or release
#   --no-daemon Run Gradle without daemon (slower but cleaner)
#
# Examples:
#   ./build.sh                    # Build standard debug APK
#   ./build.sh amazon release     # Build amazon release APK
#   ./build.sh standard debug --no-daemon  # Build without daemon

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
BUILD_TYPE=${2:-debug}
NO_DAEMON=false

# Parse arguments
for arg in "$@"; do
    case $arg in
        --no-daemon)
            NO_DAEMON=true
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

info "=========================================="
info "  GRAVITY WELL - BUILD SCRIPT"
info "=========================================="
info ""
info "Flavor:     $FLAVOR"
info "Build Type: $BUILD_TYPE"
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

# Check Java version
info "Checking Java version..."
if ! command -v java &> /dev/null; then
    error "ERROR: Java not found. Please install Java 17."
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -n 1)
info "Found: $JAVA_VERSION"

if ! echo "$JAVA_VERSION" | grep -q "17"; then
    warning "WARNING: Java 17 is recommended. You may have: $JAVA_VERSION"
fi

# Check Gradle wrapper
info ""
info "Checking Gradle wrapper..."
if [ ! -f "gradlew" ]; then
    error "ERROR: gradlew not found in $GAME_DIR"
    exit 1
fi

# Make gradlew executable
chmod +x gradlew
success "✓ Gradle wrapper found"

# Construct Gradle task name
FLAVOR_CAPITAL=$(echo "$FLAVOR" | sed 's/./\U&/')
BUILD_TYPE_CAPITAL=$(echo "$BUILD_TYPE" | sed 's/./\U&/')
GRADLE_TASK="assemble${FLAVOR_CAPITAL}${BUILD_TYPE_CAPITAL}"

info ""
info "=========================================="
info "  BUILDING APK"
info "=========================================="
info "Task: $GRADLE_TASK"
info ""

# Construct Gradle command
GRADLE_ARGS=("$GRADLE_TASK" "--stacktrace")

if [ "$NO_DAEMON" = true ]; then
    GRADLE_ARGS+=("--no-daemon")
fi

# Run Gradle build
info "Running: ./gradlew ${GRADLE_ARGS[*]}"
info ""

if ./gradlew "${GRADLE_ARGS[@]}"; then
    BUILD_EXIT_CODE=0
else
    BUILD_EXIT_CODE=$?
fi

info ""

# Check build result
if [ $BUILD_EXIT_CODE -eq 0 ]; then
    success ""
    success "=========================================="
    success "  BUILD SUCCESSFUL"
    success "=========================================="
    success ""

    # Find and display APK location
    APK_PATTERN="app/build/outputs/apk/$FLAVOR/$BUILD_TYPE/*.apk"
    APK_FILES=($(ls $APK_PATTERN 2>/dev/null || true))

    if [ ${#APK_FILES[@]} -gt 0 ]; then
        success "APK(s) built:"
        for apk in "${APK_FILES[@]}"; do
            APK_NAME=$(basename "$apk")
            APK_SIZE=$(du -h "$apk" | cut -f1)
            success "  - $APK_NAME ($APK_SIZE)"
            info "    Location: $apk"
        done
        success ""
    else
        warning "WARNING: APK file not found at expected location: $APK_PATTERN"
    fi

    # Calculate elapsed time
    END_TIME=$(date +%s)
    ELAPSED=$((END_TIME - START_TIME))
    MINUTES=$((ELAPSED / 60))
    SECONDS=$((ELAPSED % 60))
    info "Total time: ${MINUTES}m ${SECONDS}s"
    success ""

    exit 0
else
    error ""
    error "=========================================="
    error "  BUILD FAILED"
    error "=========================================="
    error ""

    # Calculate elapsed time
    END_TIME=$(date +%s)
    ELAPSED=$((END_TIME - START_TIME))
    MINUTES=$((ELAPSED / 60))
    SECONDS=$((ELAPSED % 60))
    info "Total time: ${MINUTES}m ${SECONDS}s"
    error ""

    exit 1
fi

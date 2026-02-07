#!/bin/bash
#
# security.sh - Run Security Vulnerability Scan with Trivy
#
# Usage:
#   ./security.sh [--auto-install] [--format FORMAT] [--fail-on-vuln]
#
# Options:
#   --auto-install       Auto-install Trivy if not found
#   --format FORMAT      Output format: table (default) or sarif
#   --fail-on-vuln       Fail script if critical vulnerabilities found
#
# Examples:
#   ./security.sh                              # Run scan with table output
#   ./security.sh --auto-install --fail-on-vuln  # Auto-install and fail on critical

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
AUTO_INSTALL=false
OUTPUT_FORMAT="table"
FAIL_ON_VULN=false

for arg in "$@"; do
    case $arg in
        --auto-install)
            AUTO_INSTALL=true
            ;;
        --format)
            OUTPUT_FORMAT="$2"
            shift
            ;;
        --fail-on-vuln)
            FAIL_ON_VULN=true
            ;;
    esac
done

# Start timer
START_TIME=$(date +%s)

info "=========================================="
info "  GRAVITY WELL - SECURITY SCAN"
info "=========================================="
info ""

# Change to script directory
cd "$(dirname "$0")"
cd ../..

# Scan the simpleGame directory
TARGET_DIR="simpleGame"

if [ ! -d "$TARGET_DIR" ]; then
    error "ERROR: Directory not found: $TARGET_DIR"
    exit 1
fi

info "Target directory: $TARGET_DIR"
info ""

# Check if Trivy is installed
info "Checking for Trivy installation..."
TRIVY_INSTALLED=false

if command -v trivy &> /dev/null; then
    TRIVY_VERSION=$(trivy --version 2>&1)
    if [ $? -eq 0 ]; then
        TRIVY_INSTALLED=true
        success "✓ Trivy found: $TRIVY_VERSION"
    fi
fi

if [ "$TRIVY_INSTALLED" = false ]; then
    warning "⚠ Trivy is not installed"
    info ""
    info "Trivy is a security vulnerability scanner for containers, file systems, and Git repositories."
    info ""

    INSTALL_TRIVY=false
    if [ "$AUTO_INSTALL" = true ]; then
        INSTALL_TRIVY=true
    else
        read -p "Would you like to install Trivy? (y/n) " -n 1 -r
        echo
        if [[ $REPLY =~ ^[Yy]$ ]]; then
            INSTALL_TRIVY=true
        fi
    fi

    if [ "$INSTALL_TRIVY" = true ]; then
        info ""
        info "Installing Trivy..."

        # Detect OS
        if [[ "$OSTYPE" == "darwin"* ]]; then
            # macOS
            if command -v brew &> /dev/null; then
                info "Using Homebrew to install Trivy..."
                brew install trivy
                if [ $? -eq 0 ]; then
                    success "✓ Trivy installed via Homebrew"
                    TRIVY_INSTALLED=true
                fi
            else
                info "Downloading and installing Trivy..."
                curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
                if [ $? -eq 0 ]; then
                    success "✓ Trivy installed"
                    TRIVY_INSTALLED=true
                else
                    sudo curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
                    if [ $? -eq 0 ]; then
                        success "✓ Trivy installed (with sudo)"
                        TRIVY_INSTALLED=true
                    fi
                fi
            fi
        else
            # Linux
            info "Downloading and installing Trivy..."
            curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
            if [ $? -eq 0 ]; then
                success "✓ Trivy installed"
                TRIVY_INSTALLED=true
            else
                sudo curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
                if [ $? -eq 0 ]; then
                    success "✓ Trivy installed (with sudo)"
                    TRIVY_INSTALLED=true
                else
                    error "ERROR: Failed to install Trivy"
                    exit 1
                fi
            fi
        fi
    else
        warning "Skipping security scan (Trivy not installed)"
        info ""
        info "To install Trivy manually:"
        info "  macOS:   brew install trivy"
        info "  Linux:   curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin"
        exit 0
    fi
fi

if [ "$TRIVY_INSTALLED" = true ]; then
    info ""

    # Create output directory
    OUTPUT_DIR="build/reports/security"
    mkdir -p "$OUTPUT_DIR"

    # Construct Trivy command
    TRIVY_ARGS=("fs" "--format" "$OUTPUT_FORMAT" "--severity" "CRITICAL,HIGH" "$TARGET_DIR")

    if [ "$OUTPUT_FORMAT" = "sarif" ]; then
        SARIF_OUTPUT="$OUTPUT_DIR/trivy-results.sarif"
        TRIVY_ARGS+=("--output" "$SARIF_OUTPUT")
        info "=========================================="
        info "  RUNNING SECURITY SCAN"
        info "=========================================="
        info ""
        info "Command: trivy fs --format sarif --output $SARIF_OUTPUT $TARGET_DIR"
        info ""
    else
        info "=========================================="
        info "  RUNNING SECURITY SCAN"
        info "=========================================="
        info ""
        info "Command: trivy fs --format table $TARGET_DIR"
        info ""
    fi

    # Run Trivy
    SCAN_EXIT_CODE=0
    if trivy "${TRIVY_ARGS[@]}"; then
        SCAN_EXIT_CODE=0
    else
        SCAN_EXIT_CODE=$?
    fi

    echo ""

    # Process results
    info "=========================================="
    info "  SCAN RESULTS"
    info "=========================================="
    info ""

    if [ $SCAN_EXIT_CODE -eq 0 ]; then
        success "✓ No critical or high vulnerabilities found"
        success ""

        if [ "$OUTPUT_FORMAT" = "sarif" ]; then
            info "SARIF report: $SARIF_OUTPUT"
        fi
    else
        warning "⚠ Vulnerabilities detected"

        if [ "$FAIL_ON_VULN" = true ]; then
            error ""
            error "✗ FAIL: Critical/high vulnerabilities found"
            error "  Review the output above for details"
            error ""

            END_TIME=$(date +%s)
            ELAPSED=$((END_TIME - START_TIME))
            MINUTES=$((ELAPSED / 60))
            SECONDS=$((ELAPSED % 60))
            info "Total time: ${MINUTES}m ${SECONDS}s"
            error ""

            exit 5
        else
            info ""
            info "Recommendations:"
            info "  1. Review vulnerabilities above"
            info "  2. Update dependencies to patched versions"
            info "  3. Re-run scan to verify fixes"
        fi
    fi

    echo ""

    END_TIME=$(date +%s)
    ELAPSED=$((END_TIME - START_TIME))
    MINUTES=$((ELAPSED / 60))
    SECONDS=$((ELAPSED % 60))
    info "Total time: ${MINUTES}m ${SECONDS}s"
    success ""

    exit 0
fi

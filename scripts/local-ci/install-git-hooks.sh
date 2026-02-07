#!/bin/bash
#
# install-git-hooks.sh - Install Git Pre-Commit Hooks
#
# Usage:
#   ./install-git-hooks.sh [--uninstall]
#
# Options:
#   --uninstall  Remove the pre-commit hook
#
# Examples:
#   ./install-git-hooks.sh        # Install pre-commit hook
#   ./install-git-hooks.sh --uninstall  # Remove pre-commit hook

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
UNINSTALL=false

for arg in "$@"; do
    case $arg in
        --uninstall)
            UNINSTALL=true
            ;;
    esac
done

info "=========================================="
info "  GIT HOOK INSTALLER"
info "=========================================="
info ""

# Get directories
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(dirname "$(dirname "$SCRIPT_DIR")")"
GIT_HOOKS_DIR="$PROJECT_ROOT/.git/hooks"
PRE_COMMIT_SCRIPT="$SCRIPT_DIR/pre-commit.sh"
PRE_COMMIT_HOOK="$GIT_HOOKS_DIR/pre-commit"

# Check if we're in a git repository
if [ ! -d "$PROJECT_ROOT/.git" ]; then
    error "ERROR: Not in a Git repository"
    info "Run this script from the project root"
    exit 1
fi

# Uninstall
if [ "$UNINSTALL" = true ]; then
    info "Removing pre-commit hook..."

    if [ -f "$PRE_COMMIT_HOOK" ]; then
        rm -f "$PRE_COMMIT_HOOK"
        success "✓ Pre-commit hook removed"
        info ""
        info "To restore, run: ./scripts/local-ci/install-git-hooks.sh"
    else
        warning "⚠ No pre-commit hook found"
    fi

    exit 0
fi

# Install
info "Installing pre-commit hook..."

# Check if pre-commit script exists
if [ ! -f "$PRE_COMMIT_SCRIPT" ]; then
    error "ERROR: Pre-commit script not found: $PRE_COMMIT_SCRIPT"
    exit 1
fi

# Create hooks directory if it doesn't exist
if [ ! -d "$GIT_HOOKS_DIR" ]; then
    mkdir -p "$GIT_HOOKS_DIR"
fi

# Check if hook already exists
if [ -f "$PRE_COMMIT_HOOK" ]; then
    warning "⚠ Pre-commit hook already exists"
    read -p "Overwrite? (y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        info "Installation cancelled"
        exit 0
    fi
fi

# Create the hook
cat > "$PRE_COMMIT_HOOK" <<EOF
#!/bin/bash
# Git pre-commit hook installed by local CI scripts
# To bypass: git commit --no-verify

bash "$PRE_COMMIT_SCRIPT"
exit \$?
EOF

# Make hook executable
chmod +x "$PRE_COMMIT_HOOK"

success "✓ Pre-commit hook installed"
info ""
info "Hook location: $PRE_COMMIT_HOOK"
info ""
info "The hook will run before each commit to validate:"
info "  - Compilation"
info "  - Unit tests"
info ""
info "To bypass the hook:"
info "  git commit --no-verify"
info ""
info "To remove the hook:"
info "  ./scripts/local-ci/install-git-hooks.sh --uninstall"
success ""

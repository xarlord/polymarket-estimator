#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Install Git Pre-Commit Hooks

.DESCRIPTION
    Installs the local CI pre-commit hook as a Git hook.
    Creates .git/hooks/pre-commit that calls the pre-commit script.

.PARAMETER Uninstall
    Remove the pre-commit hook

.EXAMPLE
    .\install-git-hooks.ps1
    Install pre-commit hook

.EXAMPLE
    .\install-git-hooks.ps1 -Uninstall
    Remove pre-commit hook
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory=$false)]
    [switch]$Uninstall
)

# Color output functions
function Write-ColorOutput($ForegroundColor) {
    $fc = $host.UI.RawUI.ForegroundColor
    $host.UI.RawUI.ForegroundColor = $ForegroundColor
    if ($args) {
        Write-Output $args
    }
    $host.UI.RawUI.ForegroundColor = $fc
}

function Write-Success { Write-ColorOutput Green @args }
function Write-Info { Write-ColorOutput Cyan @args }
function Write-Warning { Write-ColorOutput Yellow @args }
function Write-Error { Write-ColorOutput Red @args }

# Script starts here
$ErrorActionPreference = "Stop"

Write-Info "=========================================="
Write-Info "  GIT HOOK INSTALLER"
Write-Info "=========================================="
Write-Info ""

# Get directories
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = Split-Path -Parent $ScriptDir
$GitHooksDir = Join-Path $ProjectRoot ".git\hooks"
$PreCommitScript = Join-Path $ScriptDir "pre-commit.ps1"
$PreCommitHook = Join-Path $GitHooksDir "pre-commit"

# Check if we're in a git repository
if (-not (Test-Path (Join-Path $ProjectRoot ".git"))) {
    Write-Error "ERROR: Not in a Git repository"
    Write-Info "Run this script from the project root"
    exit 1
}

# Uninstall
if ($Uninstall) {
    Write-Info "Removing pre-commit hook..."

    if (Test-Path $PreCommitHook) {
        Remove-Item $PreCommitHook -Force
        Write-Success "✓ Pre-commit hook removed"
        Write-Info ""
        Write-Info "To restore, run: .\scripts\local-ci\install-git-hooks.ps1"
    } else {
        Write-Warning "⚠ No pre-commit hook found"
    }

    exit 0
}

# Install
Write-Info "Installing pre-commit hook..."

# Check if pre-commit script exists
if (-not (Test-Path $PreCommitScript)) {
    Write-Error "ERROR: Pre-commit script not found: $PreCommitScript"
    exit 1
}

# Create hooks directory if it doesn't exist
if (-not (Test-Path $GitHooksDir)) {
    New-Item -ItemType Directory -Path $GitHooksDir -Force | Out-Null
}

# Check if hook already exists
if (Test-Path $PreCommitHook) {
    Write-Warning "⚠ Pre-commit hook already exists"
    $Response = Read-Host "Overwrite? (y/n)"
    if ($Response -ne 'y' -and $Response -ne 'Y') {
        Write-Info "Installation cancelled"
        exit 0
    }
}

# Determine PowerShell executable
$PowerShellExe = if ($PSVersionTable.PSVersion.Major -ge 6) { "pwsh" } else { "powershell" }

# Create the hook
$HookContent = @"
#!/usr/bin/env pwsh
# Git pre-commit hook installed by local CI scripts
# To bypass: git commit --no-verify

& `$PowerShellExe -NoProfile -ExecutionPolicy Bypass -File "$PreCommitScript"
exit `$LASTEXITCODE
"@

Set-Content -Path $PreCommitHook -Value $HookContent -Force

Write-Success "✓ Pre-commit hook installed"
Write-Info ""
Write-Info "Hook location: $PreCommitHook"
Write-Info ""
Write-Info "The hook will run before each commit to validate:"
Write-Info "  - Compilation"
Write-Info "  - Unit tests"
Write-Info ""
Write-Info "To bypass the hook:"
Write-Info "  git commit --no-verify"
Write-Info ""
Write-Info "To remove the hook:"
Write-Info "  .\scripts\local-ci\install-git-hooks.ps1 -Uninstall"
Write-Success ""

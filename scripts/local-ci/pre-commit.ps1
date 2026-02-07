#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Git Pre-Commit Hook - Quick Validation

.DESCRIPTION
    Fast pre-commit validation: compile + unit tests only.
    Skips instrumented tests, lint, and security for speed.
    Can be bypassed with: git commit --no-verify

.EXAMPLE
    .\pre-commit.ps1
    Run pre-commit validation
#>

[CmdletBinding()]
param()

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
$ErrorActionPreference = "Continue"
$StartTime = Get-Date

Write-Info "=========================================="
Write-Info "  PRE-COMMIT VALIDATION"
Write-Info "=========================================="
Write-Info ""
Write-Info "Running quick checks before commit..."
Write-Info "(Bypass with: git commit --no-verify)"
Write-Info ""

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = Split-Path -Parent $ScriptDir
$GameDir = Join-Path $ProjectRoot "simpleGame"

if (-not (Test-Path $GameDir)) {
    Write-Error "ERROR: Directory not found: $GameDir"
    exit 1
}

Set-Location $GameDir

$ExitCode = 0

# Quick compile check
Write-Info "Checking compilation..."
$CompileStart = Get-Date

& .\gradlew.bat assembleStandardDebug --quiet --no-daemon
$CompileExitCode = $LASTEXITCODE

$CompileTime = (Get-Date) - $CompileStart

if ($CompileExitCode -eq 0) {
    Write-Success "✓ Compiles"
    Write-Info "  Time: $($CompileTime.ToString('mm\\:ss'))"
} else {
    Write-Error "✗ Compilation failed"
    Write-Info "  Time: $($CompileTime.ToString('mm\\:ss'))"
    $ExitCode = 1
}

Write-Info ""

# Quick unit test check
if ($ExitCode -eq 0) {
    Write-Info "Running unit tests..."
    $TestStart = Get-Date

    & .\gradlew.bat testStandardDebugUnitTest --quiet --no-daemon
    $TestExitCode = $LASTEXITCODE

    $TestTime = (Get-Date) - $TestStart

    if ($TestExitCode -eq 0) {
        Write-Success "✓ Unit tests pass"
        Write-Info "  Time: $($TestTime.ToString('mm\\:ss'))"
    } else {
        Write-Error "✗ Unit tests failed"
        Write-Info "  Time: $($TestTime.ToString('mm\\:ss'))"
        $ExitCode = 1
    }

    Write-Info ""
}

$ElapsedTime = (Get-Date) - $StartTime
Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
Write-Info ""

if ($ExitCode -eq 0) {
    Write-Success "✓ PRE-COMMIT VALIDATION PASSED"
    Write-Success ""
    exit 0
} else {
    Write-Error "✗ PRE-COMMIT VALIDATION FAILED"
    Write-Error "  Fix errors before committing, or use: git commit --no-verify"
    Write-Error ""
    exit 1
}

#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Run Complete Local CI Pipeline

.DESCRIPTION
    Runs all CI checks: build, test, lint, and security.
    Stops on first failure (fast-fail).

.PARAMETER Flavor
    Build flavor: standard (default) or amazon

.PARAMETER BuildType
    Build type: debug (default) or release

.PARAMETER SkipInstrumented
    Skip instrumented tests (requires emulator)

.PARAMETER SkipSecurity
    Skip security scan

.EXAMPLE
    .\run-all.ps1
    Run complete CI pipeline with standard debug build

.EXAMPLE
    .\run-all.ps1 -Flavor amazon -SkipInstrumented
    Run CI for amazon flavor, skip instrumented tests
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory=$false)]
    [ValidateSet('standard', 'amazon')]
    [string]$Flavor = "standard",

    [Parameter(Mandatory=$false)]
    [ValidateSet('debug', 'release')]
    [string]$BuildType = "debug",

    [Parameter(Mandatory=$false)]
    [switch]$SkipInstrumented,

    [Parameter(Mandatory=$false)]
    [switch]$SkipSecurity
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
$ErrorActionPreference = "Continue"
$StartTime = Get-Date

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Info "=========================================="
Write-Info "  GRAVITY WELL - COMPLETE CI PIPELINE"
Write-Info "=========================================="
Write-Info ""
Write-Info "Flavor:     $Flavor"
Write-Info "Build Type: $BuildType"
Write-Info ""

# Track results
$Results = @()
$OverallExitCode = 0

# Phase 1: Build
Write-Info "=========================================="
Write-Info "  PHASE 1: BUILD"
Write-Info "=========================================="
Write-Info ""

$BuildArgs = @("-Flavor", $Flavor, "-BuildType", $BuildType)
$BuildStart = Get-Date

try {
    & "$ScriptDir\build.ps1" @BuildArgs
    $BuildExitCode = $LASTEXITCODE
} catch {
    $BuildExitCode = 1
}

$BuildTime = (Get-Date) - $BuildStart

if ($BuildExitCode -eq 0) {
    $Results += [PSCustomObject]@{
        Phase = "Build"
        Status = "✓ PASSED"
        Time = $BuildTime.ToString('mm\\:ss')
        ExitCode = 0
    }
    Write-Success "✓ PHASE 1 PASSED"
} else {
    $Results += [PSCustomObject]@{
        Phase = "Build"
        Status = "✗ FAILED"
        Time = $BuildTime.ToString('mm\\:ss')
        ExitCode = $BuildExitCode
    }
    Write-Error "✗ PHASE 1 FAILED"
    $OverallExitCode = 1
}

Write-Info ""
Write-Info ""

# Phase 2: Test (only if build passed)
if ($OverallExitCode -eq 0) {
    Write-Info "=========================================="
    Write-Info "  PHASE 2: TEST"
    Write-Info "=========================================="
    Write-Info ""

    $TestArgs = @()
    if ($SkipInstrumented) {
        $TestArgs += "-SkipInstrumented"
    }

    $TestStart = Get-Date

    try {
        & "$ScriptDir\test.ps1" @TestArgs
        $TestExitCode = $LASTEXITCODE
    } catch {
        $TestExitCode = 2
    }

    $TestTime = (Get-Date) - $TestStart

    if ($TestExitCode -eq 0) {
        $Results += [PSCustomObject]@{
            Phase = "Test"
            Status = "✓ PASSED"
            Time = $TestTime.ToString('mm\\:ss')
            ExitCode = 0
        }
        Write-Success "✓ PHASE 2 PASSED"
    } else {
        $Results += [PSCustomObject]@{
            Phase = "Test"
            Status = "✗ FAILED"
            Time = $TestTime.ToString('mm\\:ss')
            ExitCode = $TestExitCode
        }
        Write-Error "✗ PHASE 2 FAILED"
        $OverallExitCode = if ($TestExitCode -ne 0) { $TestExitCode } else { 2 }
    }

    Write-Info ""
    Write-Info ""
}

# Phase 3: Lint (only if previous phases passed)
if ($OverallExitCode -eq 0) {
    Write-Info "=========================================="
    Write-Info "  PHASE 3: LINT"
    Write-Info "=========================================="
    Write-Info ""

    $LintStart = Get-Date

    try {
        & "$ScriptDir\lint.ps1" -Flavor $Flavor
        $LintExitCode = $LASTEXITCODE
    } catch {
        $LintExitCode = 3
    }

    $LintTime = (Get-Date) - $LintStart

    if ($LintExitCode -eq 0) {
        $Results += [PSCustomObject]@{
            Phase = "Lint"
            Status = "✓ PASSED"
            Time = $LintTime.ToString('mm\\:ss')
            ExitCode = 0
        }
        Write-Success "✓ PHASE 3 PASSED"
    } else {
        $Results += [PSCustomObject]@{
            Phase = "Lint"
            Status = "✗ FAILED"
            Time = $LintTime.ToString('mm\\:ss')
            ExitCode = $LintExitCode
        }
        Write-Error "✗ PHASE 3 FAILED"
        $OverallExitCode = if ($OverallExitCode -eq 0) { 3 } else { $OverallExitCode }
    }

    Write-Info ""
    Write-Info ""
}

# Phase 4: Security (only if previous phases passed)
if ($OverallExitCode -eq 0 -and -not $SkipSecurity) {
    Write-Info "=========================================="
    Write-Info "  PHASE 4: SECURITY"
    Write-Info "=========================================="
    Write-Info ""

    $SecurityStart = Get-Date

    try {
        & "$ScriptDir\security.ps1" -AutoInstall
        $SecurityExitCode = $LASTEXITCODE
    } catch {
        $SecurityExitCode = 5
    }

    $SecurityTime = (Get-Date) - $SecurityStart

    if ($SecurityExitCode -eq 0) {
        $Results += [PSCustomObject]@{
            Phase = "Security"
            Status = "✓ PASSED"
            Time = $SecurityTime.ToString('mm\\:ss')
            ExitCode = 0
        }
        Write-Success "✓ PHASE 4 PASSED"
    } else {
        $Results += [PSCustomObject]@{
            Phase = "Security"
            Status = "✗ FAILED"
            Time = $SecurityTime.ToString('mm\\:ss')
            ExitCode = $SecurityExitCode
        }
        Write-Error "✗ PHASE 4 FAILED"
        $OverallExitCode = if ($OverallExitCode -eq 0) { 5 } else { $OverallExitCode }
    }

    Write-Info ""
    Write-Info ""
}

# Summary
Write-Info "=========================================="
Write-Info "  PIPELINE SUMMARY"
Write-Info "=========================================="
Write-Info ""

$Results | Format-Table -AutoSize

Write-Info ""

$ElapsedTime = (Get-Date) - $StartTime
Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
Write-Info ""

if ($OverallExitCode -eq 0) {
    Write-Success "=========================================="
    Write-Success "  ✓ ALL PHASES PASSED"
    Write-Success "=========================================="
    Write-Success ""
    exit 0
} else {
    Write-Error "=========================================="
    Write-Error "  ✗ PIPELINE FAILED"
    Write-Error "=========================================="
    Write-Error ""
    Write-Error "Exit code: $OverallExitCode"
    Write-Error ""

    switch ($OverallExitCode) {
        1 { Write-Error "Phase: Build" }
        2 { Write-Error "Phase: Test" }
        3 { Write-Error "Phase: Lint" }
        4 { Write-Error "Phase: Coverage" }
        5 { Write-Error "Phase: Security" }
    }

    Write-Error ""
    exit $OverallExitCode
}

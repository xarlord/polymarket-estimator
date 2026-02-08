#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Run Gravity Well Android Tests

.DESCRIPTION
    Runs unit tests, instrumented tests, and generates coverage reports.
    Enforces 90% minimum coverage with warnings below 95%.

.PARAMETER SkipInstrumented
    Skip instrumented tests (requires emulator)

.PARAMETER SkipCoverage
    Skip coverage verification

.EXAMPLE
    .\test.ps1
    Run all tests with coverage verification

.EXAMPLE
    .\test.ps1 -SkipInstrumented
    Run unit tests only (no emulator required)
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory=$false)]
    [switch]$SkipInstrumented,

    [Parameter(Mandatory=$false)]
    [switch]$SkipCoverage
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
$StartTime = Get-Date

Write-Info "=========================================="
Write-Info "  GRAVITY WELL - TEST SCRIPT"
Write-Info "=========================================="
Write-Info ""

# Change to simpleGame directory
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = Split-Path -Parent $ScriptDir
$GameDir = Join-Path $ProjectRoot "simpleGame"

if (-not (Test-Path $GameDir)) {
    Write-Error "ERROR: Directory not found: $GameDir"
    exit 1
}

Set-Location $GameDir
Write-Info "Working directory: $GameDir"
Write-Info ""

$TestExitCode = 0
$CoverageExitCode = 0

# Phase 1: Unit Tests
Write-Info "=========================================="
Write-Info "  PHASE 1: UNIT TESTS"
Write-Info "=========================================="
Write-Info ""

$UnitTestsStart = Get-Date
Write-Info "Running: .\gradlew.bat testStandardDebugUnitTest --stacktrace"
Write-Info ""

& .\gradlew.bat testStandardDebugUnitTest --stacktrace
$UnitTestsExitCode = $LASTEXITCODE

$UnitTestsTime = (Get-Date) - $UnitTestsStart
Write-Info ""

if ($UnitTestsExitCode -eq 0) {
    Write-Success "✓ Unit tests passed"
    Write-Info "Time: $($UnitTestsTime.ToString('mm\\:ss'))"
} else {
    Write-Error "✗ Unit tests failed"
    Write-Info "Time: $($UnitTestsTime.ToString('mm\\:ss'))"
    $TestExitCode = 2
}

Write-Info ""

# Phase 2: Instrumented Tests (optional)
if (-not $SkipInstrumented) {
    Write-Info "=========================================="
    Write-Info "  PHASE 2: INSTRUMENTED TESTS"
    Write-Info "=========================================="
    Write-Info ""

    # Check for emulator
    $EmulatorRunning = $false
    try {
        $ADBDevices = adb devices 2>&1
        if ($ADBDevices -match "emulator-\d+.*device") {
            $EmulatorRunning = $true
        }
    } catch {
        # adb not found or error
    }

    if ($EmulatorRunning) {
        Write-Info "Emulator detected. Running instrumented tests..."
        Write-Info ""

        $InstrumentedStart = Get-Date
        Write-Info "Running: .\gradlew.bat connectedStandardDebugAndroidTest --stacktrace"
        Write-Info ""

        & .\gradlew.bat connectedStandardDebugAndroidTest --stacktrace
        $InstrumentedExitCode = $LASTEXITCODE

        $InstrumentedTime = (Get-Date) - $InstrumentedStart
        Write-Info ""

        if ($InstrumentedExitCode -eq 0) {
            Write-Success "✓ Instrumented tests passed"
            Write-Info "Time: $($InstrumentedTime.ToString('mm\\:ss'))"
        } else {
            Write-Error "✗ Instrumented tests failed"
            Write-Info "Time: $($InstrumentedTime.ToString('mm\\:ss'))"
            $TestExitCode = 2
        }
    } else {
        Write-Warning "⚠ No emulator detected. Skipping instrumented tests."
        Write-Info "To run instrumented tests:"
        Write-Info "  1. Start Android emulator: emulator -avd <avd_name>"
        Write-Info "  2. Or use -SkipInstrumented to suppress this message"
    }
} else {
    Write-Info "=========================================="
    Write-Info "  PHASE 2: INSTRUMENTED TESTS (SKIPPED)"
    Write-Info "=========================================="
    Write-Info ""
    Write-Warning "Instrumented tests skipped by user request"
}

Write-Info ""

# Phase 3: Coverage Report
if ($TestExitCode -eq 0 -or $SkipCoverage) {
    Write-Info "=========================================="
    Write-Info "  PHASE 3: COVERAGE REPORT"
    Write-Info "=========================================="
    Write-Info ""

    $CoverageStart = Get-Date
    Write-Info "Running: .\gradlew.bat jacocoTestReport --stacktrace"
    Write-Info ""

    & .\gradlew.bat jacocoTestReport --stacktrace
    $CoverageReportExitCode = $LASTEXITCODE

    Write-Info ""

    if ($CoverageReportExitCode -eq 0) {
        Write-Success "✓ Coverage report generated"

        # Try to parse coverage percentage
        $CoverageXml = "app\build\reports\jacoco\jacocoTestReport\jacocoTestReport.xml"
        if (Test-Path $CoverageXml) {
            try {
                [xml]$Xml = Get-Content $CoverageXml
                $Counter = $Xml.report.counter | Where-Object { $_.type -eq "INSTRUCTION" }
                if ($Counter) {
                    $Missed = [int]$Counter.missed
                    $Covered = [int]$Counter.covered
                    $Total = $Missed + $Covered
                    if ($Total -gt 0) {
                        $Percentage = [math]::Round(($Covered / $Total) * 100, 2)
                        Write-Info "Coverage: $Percentage%"

                        # Coverage thresholds
                        if ($Percentage -lt 90) {
                            Write-Error "✗ FAIL: Coverage $Percentage`% is below 90`% minimum"
                            $CoverageExitCode = 4
                        } elseif ($Percentage -lt 95) {
                            Write-Warning "⚠ WARNING: Coverage $Percentage`% is below 95`%"
                            Write-Warning "  Target is 100`% coverage"
                        } else {
                            Write-Success "✓ Excellent coverage!"
                            if ($Percentage -lt 100) {
                                Write-Info "  Target is 100`% coverage"
                            } else {
                                Write-Success "  ✓ 100`% coverage achieved!"
                            }
                        }
                    }
                }
            } catch {
                Write-Warning "Could not parse coverage percentage from XML"
            }
        }

        # Coverage verification (enforces 90% minimum)
        if (-not $SkipCoverage) {
            Write-Info ""
            Write-Info "Verifying coverage meets minimum (90`%)..."
            & .\gradlew.bat jacocoTestCoverageVerification --stacktrace
            $VerificationExitCode = $LASTEXITCODE

            if ($VerificationExitCode -eq 0) {
                Write-Success "✓ Coverage verification passed"
            } else {
                Write-Error "✗ Coverage verification failed"
                $CoverageExitCode = 4
            }
        }

        $CoverageTime = (Get-Date) - $CoverageStart
        Write-Info "Time: $($CoverageTime.ToString('mm\\:ss'))"
    } else {
        Write-Error "✗ Coverage report generation failed"
        $CoverageExitCode = 4
    }
}

Write-Info ""

# Summary
Write-Info "=========================================="
Write-Info "  SUMMARY"
Write-Info "=========================================="
Write-Info ""

if ($TestExitCode -eq 0 -and $CoverageExitCode -eq 0) {
    Write-Success "✓ ALL TESTS PASSED"
    Write-Success ""

    $ElapsedTime = (Get-Date) - $StartTime
    Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
    Write-Info ""

    # Output locations
    Write-Info "Test results: app\build\test-results\"
    Write-Info "Coverage report: app\build\reports\jacoco\jacocoTestReport\"
    Write-Info "  HTML: app\build\reports\jacoco\jacocoTestReport\index.html"
    Write-Success ""

    exit 0
} else {
    Write-Error "✗ TESTS FAILED"

    if ($TestExitCode -ne 0) {
        Write-Error "  Unit/Instrumented tests failed"
    }
    if ($CoverageExitCode -ne 0) {
        Write-Error "  Coverage below minimum (90`%)"
    }

    Write-Error ""

    $ElapsedTime = (Get-Date) - $StartTime
    Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
    Write-Error ""

    if ($TestExitCode -ne 0) {
        exit $TestExitCode
    } else {
        exit $CoverageExitCode
    }
}

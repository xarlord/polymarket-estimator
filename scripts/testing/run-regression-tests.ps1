# Regression Tests - Full Validation
# Runs all unit tests and instrumented tests
# Expected time: ~10 minutes

param(
    [switch]$Verbose = $false,
    [switch]$SkipEmulator = $false
)

$ErrorActionPreference = "Continue"
$StartTime = Get-Date

Write-Host "================================" -ForegroundColor Cyan
Write-Host "  REGRESSION TESTS" -ForegroundColor Cyan
Write-Host "  Full Validation Suite" -ForegroundColor Cyan
Write-Host "================================" -ForegroundColor Cyan
Write-Host ""

# Change to project directory
$ProjectRoot = "$PSScriptRoot\..\.."
Set-Location $ProjectRoot

Write-Host "Project Root: $ProjectRoot" -ForegroundColor Gray
Write-Host ""

# Test Summary
$TotalSuites = 0
$PassedSuites = 0
$FailedSuites = 0
$SuiteResults = @()

# ============================================================
# 1. All Unit Tests
# ============================================================

Write-Host "Phase 1: All Unit Tests (~39 tests)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

$UnitTestsStart = Get-Date
$UnitTestOutput = .\gradlew.bat test 2>&1
$UnitTestsExitCode = $LASTEXITCODE
$UnitTestsDuration = (Get-Date) - $UnitTestsStart

if ($UnitTestsExitCode -eq 0) {
    Write-Host "  ✓ All Unit Tests PASSED" -ForegroundColor Green
    Write-Host "    Duration: $($UnitTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $PassedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Unit Tests"
        Status = "PASSED"
        Duration = "$($UnitTestsDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Unit Tests FAILED" -ForegroundColor Red
    Write-Host "    Duration: $($UnitTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Unit Tests"
        Status = "FAILED"
        Duration = "$($UnitTestsDuration.TotalSeconds.ToString('0.00'))s"
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 2. All Instrumented Tests (if emulator available)
# ============================================================

Write-Host "Phase 2: All Instrumented Tests (~50 tests)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

if ($SkipEmulator) {
    Write-Host "  Skipping emulator tests (-SkipEmulator specified)" -ForegroundColor Yellow
    $SuiteResults += [PSCustomObject]@{
        Suite = "Instrumented Tests"
        Status = "SKIPPED"
        Duration = "N/A"
    }
} else {
    $EmulatorCheck = adb devices 2>&1
    $EmulatorRunning = $EmulatorCheck -match "emulator"

    if ($EmulatorRunning) {
        Write-Host "  Emulator detected, running instrumented tests..." -ForegroundColor Green

        $InstrumentedTestsStart = Get-Date
        $InstrumentedOutput = .\gradlew.bat connectedAndroidTest 2>&1
        $InstrumentedExitCode = $LASTEXITCODE
        $InstrumentedDuration = (Get-Date) - $InstrumentedTestsStart

        if ($InstrumentedExitCode -eq 0) {
            Write-Host "  ✓ All Instrumented Tests PASSED" -ForegroundColor Green
            Write-Host "    Duration: $($InstrumentedDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
            $PassedSuites++
            $SuiteResults += [PSCustomObject]@{
                Suite = "Instrumented Tests"
                Status = "PASSED"
                Duration = "$($InstrumentedDuration.TotalSeconds.ToString('0.00'))s"
            }
        } else {
            Write-Host "  ✗ Instrumented Tests FAILED" -ForegroundColor Red
            Write-Host "    Duration: $($InstrumentedDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
            $FailedSuites++
            $SuiteResults += [PSCustomObject]@{
                Suite = "Instrumented Tests"
                Status = "FAILED"
                Duration = "$($InstrumentedDuration.TotalSeconds.ToString('0.00'))s"
            }
        }
    } else {
        Write-Host "  No emulator detected, skipping instrumented tests" -ForegroundColor Yellow
        Write-Host "  Start emulator with: emulator -avd Pixel_7_Pro" -ForegroundColor Gray
        $SuiteResults += [PSCustomObject]@{
            Suite = "Instrumented Tests"
            Status = "SKIPPED"
            Duration = "N/A"
        }
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 3. Lint Checks
# ============================================================

Write-Host "Phase 3: Lint Checks" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

$LintStart = Get-Date
$LintOutput = .\gradlew.bat lintDebug 2>&1
$LintExitCode = $LASTEXITCODE
$LintDuration = (Get-Date) - $LintStart

if ($LintExitCode -eq 0) {
    Write-Host "  ✓ Lint Checks PASSED" -ForegroundColor Green
    Write-Host "    Duration: $($LintDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $PassedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Lint"
        Status = "PASSED"
        Duration = "$($LintDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Lint Checks FAILED" -ForegroundColor Red
    Write-Host "    Duration: $($LintDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Lint"
        Status = "FAILED"
        Duration = "$($LintDuration.TotalSeconds.ToString('0.00'))s"
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 4. Build Verification
# ============================================================

Write-Host "Phase 4: Build Verification" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

$BuildStart = Get-Date
$BuildOutput = .\gradlew.bat assembleDebug 2>&1
$BuildExitCode = $LASTEXITCODE
$BuildDuration = (Get-Date) - $BuildStart

if ($BuildExitCode -eq 0) {
    Write-Host "  ✓ Debug Build PASSED" -ForegroundColor Green
    Write-Host "    Duration: $($BuildDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $PassedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Debug Build"
        Status = "PASSED"
        Duration = "$($BuildDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Debug Build FAILED" -ForegroundColor Red
    Write-Host "    Duration: $($BuildDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Debug Build"
        Status = "FAILED"
        Duration = "$($BuildDuration.TotalSeconds.ToString('0.00'))s"
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# Summary
# ============================================================

$EndTime = Get-Date
$Duration = $EndTime - $StartTime

Write-Host "================================" -ForegroundColor Cyan
Write-Host "  REGRESSION TEST SUMMARY" -ForegroundColor Cyan
Write-Host "================================" -ForegroundColor Cyan
Write-Host ""

Write-Host "Total Test Suites:  $TotalSuites" -ForegroundColor White
Write-Host "Passed:             $PassedSuites" -ForegroundColor Green
Write-Host "Failed:             $FailedSuites" -ForegroundColor $(if ($FailedSuites -gt 0) { "Red" } else { "Green" })
Write-Host ""

Write-Host "Total Duration:      $($Duration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor White
Write-Host "Total Duration:      $($Duration.TotalMinutes.ToString('0.00')) minutes" -ForegroundColor White
Write-Host ""

# Suite Results Table
if ($SuiteResults.Count -gt 0) {
    Write-Host "Suite Results:" -ForegroundColor White
    $SuiteResults | Format-Table -AutoSize
}

Write-Host ""

# Exit with appropriate code
if ($FailedSuites -gt 0) {
    Write-Host "❌ REGRESSION TESTS FAILED" -ForegroundColor Red
    exit 1
} else {
    Write-Host "✅ ALL REGRESSION TESTS PASSED" -ForegroundColor Green
    exit 0
}

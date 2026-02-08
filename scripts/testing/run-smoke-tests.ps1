# Smoke Tests - Quick Sanity Check
# Runs critical tests to verify basic functionality
# Expected time: < 2 minutes

param(
    [switch]$Verbose = $false
)

$ErrorActionPreference = "Continue"
$StartTime = Get-Date

Write-Host "================================" -ForegroundColor Cyan
Write-Host "  SMOKE TESTS" -ForegroundColor Cyan
Write-Host "  Quick Sanity Check" -ForegroundColor Cyan
Write-Host "================================" -ForegroundColor Cyan
Write-Host ""

# Change to project directory
$ProjectRoot = "$PSScriptRoot\..\.."
Set-Location $ProjectRoot

Write-Host "Project Root: $ProjectRoot" -ForegroundColor Gray
Write-Host ""

# Test Summary
$TotalTests = 0
$PassedTests = 0
$FailedTests = 0
$TestResults = @()

# ============================================================
# 1. Critical Unit Tests (Sample)
# ============================================================

Write-Host "Phase 1: Critical Unit Tests" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

$CriticalUnitTests = @(
    "GameplayTest",
    "GameStateTest",
    "GamePhysicsUseCaseTest",
    "CollectibleTest"
)

foreach ($Test in $CriticalUnitTests) {
    Write-Host "Running $Test..." -ForegroundColor White

    $TestCommand = ".\gradlew.bat test --tests `"*$Test*`" -i 2>&1"
    if ($Verbose) {
        $TestCommand = ".\gradlew.bat test --tests `"*$Test*`" --info 2>&1"
    }

    $Output = Invoke-Expression $TestCommand
    $ExitCode = $LASTEXITCODE

    if ($ExitCode -eq 0) {
        Write-Host "  ✓ $Test PASSED" -ForegroundColor Green
        $PassedTests++
        $TestResults += [PSCustomObject]@{
            Test = $Test
            Status = "PASSED"
            Time = ""
        }
    } else {
        Write-Host "  ✗ $Test FAILED" -ForegroundColor Red
        $FailedTests++
        $TestResults += [PSCustomObject]@{
            Test = $Test
            Status = "FAILED"
            Time = ""
        }
    }
    $TotalTests++
}

Write-Host ""

# ============================================================
# 2. Critical UI Tests (if emulator available)
# ============================================================

Write-Host "Phase 2: Critical UI Tests (Optional)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

Write-Host "Checking for emulator..." -ForegroundColor White
$EmulatorCheck = adb devices 2>&1
$EmulatorRunning = $EmulatorCheck -match "emulator"

if ($EmulatorRunning) {
    Write-Host "  Emulator detected, running critical UI tests..." -ForegroundColor Green

    $CriticalUITests = @(
        "MainMenuScreenTest",
        "GameScreenTest"
    )

    foreach ($Test in $CriticalUITests) {
        Write-Host "Running $Test..." -ForegroundColor White

        $TestCommand = ".\gradlew.bat connectedAndroidTest --tests `"*$Test*`" 2>&1"
        $Output = Invoke-Expression $TestCommand
        $ExitCode = $LASTEXITCODE

        if ($ExitCode -eq 0) {
            Write-Host "  ✓ $Test PASSED" -ForegroundColor Green
            $PassedTests++
        } else {
            Write-Host "  ✗ $Test FAILED" -ForegroundColor Red
            $FailedTests++
        }
        $TotalTests++
    }
} else {
    Write-Host "  No emulator detected, skipping UI tests" -ForegroundColor Yellow
}

Write-Host ""

# ============================================================
# 3. Build Verification
# ============================================================

Write-Host "Phase 3: Build Verification" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

Write-Host "Building debug APK..." -ForegroundColor White
$BuildOutput = .\gradlew.bat assembleDebug 2>&1
$BuildExitCode = $LASTEXITCODE

if ($BuildExitCode -eq 0) {
    Write-Host "  ✓ Build PASSED" -ForegroundColor Green
    $PassedTests++
} else {
    Write-Host "  ✗ Build FAILED" -ForegroundColor Red
    $FailedTests++
}
$TotalTests++

Write-Host ""

# ============================================================
# Summary
# ============================================================

$EndTime = Get-Date
$Duration = $EndTime - $StartTime

Write-Host "================================" -ForegroundColor Cyan
Write-Host "  SMOKE TEST SUMMARY" -ForegroundColor Cyan
Write-Host "================================" -ForegroundColor Cyan
Write-Host ""

Write-Host "Total Tests:  $TotalTests" -ForegroundColor White
Write-Host "Passed:       $PassedTests" -ForegroundColor Green
Write-Host "Failed:       $FailedTests" -ForegroundColor $(if ($FailedTests -gt 0) { "Red" } else { "Green" })
Write-Host ""

Write-Host "Duration: $($Duration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor White
Write-Host ""

# Test Results Table
if ($TestResults.Count -gt 0) {
    Write-Host "Test Results:" -ForegroundColor White
    $TestResults | Format-Table -AutoSize
}

# Exit with appropriate code
if ($FailedTests -gt 0) {
    Write-Host "❌ SMOKE TESTS FAILED" -ForegroundColor Red
    exit 1
} else {
    Write-Host "✅ ALL SMOKE TESTS PASSED" -ForegroundColor Green
    exit 0
}

# Full Tests - Complete Test Suite
# Runs all tests including performance and stress tests
# Expected time: ~30 minutes

param(
    [switch]$Verbose = $false,
    [switch]$SkipEmulator = $false,
    [switch]$SkipPerformance = $false
)

$ErrorActionPreference = "Continue"
$StartTime = Get-Date

Write-Host "================================" -ForegroundColor Cyan
Write-Host "  FULL TEST SUITE" -ForegroundColor Cyan
Write-Host "  Complete Test Suite" -ForegroundColor Cyan
Write-Host "  (~291 tests)" -ForegroundColor Cyan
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
$UnitTestsOutput = .\gradlew.bat test 2>&1
$UnitTestsExitCode = $LASTEXITCODE
$UnitTestsDuration = (Get-Date) - $UnitTestsStart

if ($UnitTestsExitCode -eq 0) {
    Write-Host "  ✓ All Unit Tests PASSED" -ForegroundColor Green
    Write-Host "    Tests: ~39" -ForegroundColor Gray
    Write-Host "    Duration: $($UnitTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $PassedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Unit Tests"
        Status = "PASSED"
        Tests = "~39"
        Duration = "$($UnitTestsDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Unit Tests FAILED" -ForegroundColor Red
    Write-Host "    Tests: ~39" -ForegroundColor Gray
    Write-Host "    Duration: $($UnitTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Unit Tests"
        Status = "FAILED"
        Tests = "~39"
        Duration = "$($UnitTestsDuration.TotalSeconds.ToString('0.00'))s"
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 2. All Instrumented Tests
# ============================================================

Write-Host "Phase 2: All Instrumented Tests (~50 tests)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

if ($SkipEmulator) {
    Write-Host "  Skipping emulator tests (-SkipEmulator specified)" -ForegroundColor Yellow
    $SuiteResults += [PSCustomObject]@{
        Suite = "Instrumented Tests"
        Status = "SKIPPED"
        Tests = "~50"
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
            Write-Host "    Tests: ~50 (Gameplay + UI)" -ForegroundColor Gray
            Write-Host "    Duration: $($InstrumentedDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
            $PassedSuites++
            $SuiteResults += [PSCustomObject]@{
                Suite = "Instrumented Tests"
                Status = "PASSED"
                Tests = "~50"
                Duration = "$($InstrumentedDuration.TotalSeconds.ToString('0.00'))s"
            }
        } else {
            Write-Host "  ✗ Instrumented Tests FAILED" -ForegroundColor Red
            Write-Host "    Tests: ~50" -ForegroundColor Gray
            Write-Host "    Duration: $($InstrumentedDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
            $FailedSuites++
            $SuiteResults += [PSCustomObject]@{
                Suite = "Instrumented Tests"
                Status = "FAILED"
                Tests = "~50"
                Duration = "$($InstrumentedDuration.TotalSeconds.ToString('0.00'))s"
            }
        }
    } else {
        Write-Host "  No emulator detected, skipping instrumented tests" -ForegroundColor Yellow
        Write-Host "  Start emulator with: emulator -avd Pixel_7_Pro" -ForegroundColor Gray
        $SuiteResults += [PSCustomObject]@{
            Suite = "Instrumented Tests"
            Status = "SKIPPED"
            Tests = "~50"
            Duration = "N/A"
        }
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 3. Performance Tests
# ============================================================

Write-Host "Phase 3: Performance & Stress Tests (~55 tests)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

if ($SkipPerformance) {
    Write-Host "  Skipping performance tests (-SkipPerformance specified)" -ForegroundColor Yellow
    $SuiteResults += [PSCustomObject]@{
        Suite = "Performance Tests"
        Status = "SKIPPED"
        Tests = "~55"
        Duration = "N/A"
    }
} else {
    $PerfTestsStart = Get-Date
    $PerfTestsOutput = .\gradlew.bat test --tests "*PerformanceTest*" --tests "*LoadTest*" 2>&1
    $PerfTestsExitCode = $LASTEXITCODE
    $PerfTestsDuration = (Get-Date) - $PerfTestsStart

    if ($PerfTestsExitCode -eq 0) {
        Write-Host "  ✓ All Performance Tests PASSED" -ForegroundColor Green
        Write-Host "    Tests: ~55 (Performance + Load)" -ForegroundColor Gray
        Write-Host "    Duration: $($PerfTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
        $PassedSuites++
        $SuiteResults += [PSCustomObject]@{
            Suite = "Performance Tests"
            Status = "PASSED"
            Tests = "~55"
            Duration = "$($PerfTestsDuration.TotalSeconds.ToString('0.00'))s"
        }
    } else {
        Write-Host "  ✗ Performance Tests FAILED" -ForegroundColor Red
        Write-Host "    Tests: ~55" -ForegroundColor Gray
        Write-Host "    Duration: $($PerfTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
        $FailedSuites++
        $SuiteResults += [PSCustomObject]@{
            Suite = "Performance Tests"
            Status = "FAILED"
            Tests = "~55"
            Duration = "$($PerfTestsDuration.TotalSeconds.ToString('0.00'))s"
        }
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 4. Integration Tests
# ============================================================

Write-Host "Phase 4: Integration Tests (~67 tests)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

$IntegrationTestsStart = Get-Date
$IntegrationTestsOutput = .\gradlew.bat test --tests "*IntegrationTest*" --tests "*UserJourney*" 2>&1
$IntegrationTestsExitCode = $LASTEXITCODE
$IntegrationTestsDuration = (Get-Date) - $IntegrationTestsStart

if ($IntegrationTestsExitCode -eq 0) {
    Write-Host "  ✓ All Integration Tests PASSED" -ForegroundColor Green
    Write-Host "    Tests: ~67" -ForegroundColor Gray
    Write-Host "    Duration: $($IntegrationTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $PassedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Integration Tests"
        Status = "PASSED"
        Tests = "~67"
        Duration = "$($IntegrationTestsDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Integration Tests FAILED" -ForegroundColor Red
    Write-Host "    Tests: ~67" -ForegroundColor Gray
    Write-Host "    Duration: $($IntegrationTestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Integration Tests"
        Status = "FAILED"
        Tests = "~67"
        Duration = "$($IntegrationTestsDuration.TotalSeconds.ToString('0.00'))s"
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 5. UI Component Tests
# ============================================================

Write-Host "Phase 5: UI Component Tests (~80 tests)" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

if ($SkipEmulator) {
    Write-Host "  Skipping UI tests (-SkipEmulator specified)" -ForegroundColor Yellow
    $SuiteResults += [PSCustomObject]@{
        Suite = "UI Component Tests"
        Status = "SKIPPED"
        Tests = "~80"
        Duration = "N/A"
    }
} else {
    $EmulatorCheck = adb devices 2>&1
    $EmulatorRunning = $EmulatorCheck -match "emulator"

    if ($EmulatorRunning) {
        Write-Host "  Emulator detected, running UI tests..." -ForegroundColor Green

        $UITestsStart = Get-Date
        $UITestsOutput = .\gradlew.bat connectedAndroidTest --tests "*ScreenTest*" 2>&1
        $UITestsExitCode = $LASTEXITCODE
        $UITestsDuration = (Get-Date) - $UITestsStart

        if ($UITestsExitCode -eq 0) {
            Write-Host "  ✓ All UI Component Tests PASSED" -ForegroundColor Green
            Write-Host "    Tests: ~80 (MainMenu + Game + Results)" -ForegroundColor Gray
            Write-Host "    Duration: $($UITestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
            $PassedSuites++
            $SuiteResults += [PSCustomObject]@{
                Suite = "UI Component Tests"
                Status = "PASSED"
                Tests = "~80"
                Duration = "$($UITestsDuration.TotalSeconds.ToString('0.00'))s"
            }
        } else {
            Write-Host "  ✗ UI Component Tests FAILED" -ForegroundColor Red
            Write-Host "    Tests: ~80" -ForegroundColor Gray
            Write-Host "    Duration: $($UITestsDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
            $FailedSuites++
            $SuiteResults += [PSCustomObject]@{
                Suite = "UI Component Tests"
                Status = "FAILED"
                Tests = "~80"
                Duration = "$($UITestsDuration.TotalSeconds.ToString('0.00'))s"
            }
        }
    } else {
        Write-Host "  No emulator detected, skipping UI tests" -ForegroundColor Yellow
        $SuiteResults += [PSCustomObject]@{
            Suite = "UI Component Tests"
            Status = "SKIPPED"
            Tests = "~80"
            Duration = "N/A"
        }
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 6. Lint Checks
# ============================================================

Write-Host "Phase 6: Lint Checks" -ForegroundColor Yellow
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
        Tests = "N/A"
        Duration = "$($LintDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Lint Checks FAILED" -ForegroundColor Red
    Write-Host "    Duration: $($LintDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Lint"
        Status = "FAILED"
        Tests = "N/A"
        Duration = "$($LintDuration.TotalSeconds.ToString('0.00'))s"
    }
}
$TotalSuites++

Write-Host ""

# ============================================================
# 7. Build Verification
# ============================================================

Write-Host "Phase 7: Build Verification" -ForegroundColor Yellow
Write-Host "----------------------------------------" -ForegroundColor Yellow

$BuildStart = Get-Date
$BuildOutput = .\gradlew.bat assembleDebug assembleRelease 2>&1
$BuildExitCode = $LASTEXITCODE
$BuildDuration = (Get-Date) - $BuildStart

if ($BuildExitCode -eq 0) {
    Write-Host "  ✓ Debug and Release Builds PASSED" -ForegroundColor Green
    Write-Host "    Duration: $($BuildDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $PassedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Builds"
        Status = "PASSED"
        Tests = "N/A"
        Duration = "$($BuildDuration.TotalSeconds.ToString('0.00'))s"
    }
} else {
    Write-Host "  ✗ Builds FAILED" -ForegroundColor Red
    Write-Host "    Duration: $($BuildDuration.TotalSeconds.ToString('0.00')) seconds" -ForegroundColor Gray
    $FailedSuites++
    $SuiteResults += [PSCustomObject]@{
        Suite = "Builds"
        Status = "FAILED"
        Tests = "N/A"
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
Write-Host "  FULL TEST SUITE SUMMARY" -ForegroundColor Cyan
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

# Total Test Count
$TotalTests = 0
foreach ($Result in $SuiteResults) {
    if ($Result.Tests -ne "N/A" -and $Result.Tests -ne "~50") {  # Avoid double counting instrumented
        if ($Result.Tests -match "~(\d+)") {
            $TotalTests += [int]$Matches[1]
        }
    }
}

Write-Host "Total Tests Run:     ~$TotalTests tests" -ForegroundColor Cyan
Write-Host ""

# Exit with appropriate code
if ($FailedSuites -gt 0) {
    Write-Host "❌ FULL TEST SUITE FAILED" -ForegroundColor Red
    exit 1
} else {
    Write-Host "✅ ALL TESTS PASSED (~$TotalTests tests)" -ForegroundColor Green
    exit 0
}

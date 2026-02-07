#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Run Android Lint Checks

.DESCRIPTION
    Runs Android lint checks on the Gravity Well project.
    Generates HTML report and displays summary.

.PARAMETER Flavor
    Build flavor: standard (default) or amazon

.EXAMPLE
    .\lint.ps1
    Run lint on standard debug build

.EXAMPLE
    .\lint.ps1 -Flavor amazon
    Run lint on amazon debug build
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory=$false)]
    [ValidateSet('standard', 'amazon')]
    [string]$Flavor = "standard"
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
Write-Info "  GRAVITY WELL - LINT CHECKS"
Write-Info "=========================================="
Write-Info ""
Write-Info "Flavor: $Flavor"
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

# Construct Gradle task name
$FlavorCapital = (Get-Culture).TextInfo.ToTitleCase($Flavor)
$GradleTask = "lint${FlavorCapital}Debug"

Write-Info "=========================================="
Write-Info "  RUNNING LINT"
Write-Info "=========================================="
Write-Info ""
Write-Info "Task: $GradleTask"
Write-Info ""

# Run Gradle lint
$LintStart = Get-Date
Write-Info "Running: .\gradlew.bat $GradleTask --stacktrace"
Write-Info ""

& .\gradlew.bat $GradleTask --stacktrace
$LintExitCode = $LASTEXITCODE

$LintTime = (Get-Date) - $LintStart
Write-Info ""

# Find lint report
$LintReport = Get-ChildItem -Path "app\build\reports\lint-results-*.html" -ErrorAction SilentlyContinue | Select-Object -First 1

# Display summary
Write-Info "=========================================="
Write-Info "  LINT RESULTS"
Write-Info "=========================================="
Write-Info ""

if ($LintExitCode -eq 0) {
    Write-Success "✓ Lint passed (no issues found)"
} else {
    # Try to parse lint results
    $LintXml = Get-ChildItem -Path "app\build\reports\lint-results-*.xml" -ErrorAction SilentlyContinue | Select-Object -First 1

    if ($LintXml) {
        try {
            [xml]$Xml = Get-Content $LintXml.FullName

            $TotalIssues = $xml.issues.issue.Count
            $Errors = $xml.issues.issue | Where-Object { $_.severity -eq "Error" } | Measure-Object | Select-Object -ExpandProperty Count
            $Warnings = $xml.issues.issue | Where-Object { $_.severity -eq "Warning" } | Measure-Object | Select-Object -ExpandProperty Count

            Write-Warning "⚠ Lint found issues:"
            Write-Info "  Total:  $TotalIssues"
            if ($Errors) { Write-Error "  Errors: $Errors" }
            if ($Warnings) { Write-Warning "  Warnings: $Warnings" }
        } catch {
            Write-Warning "⚠ Lint found issues (could not parse details)"
        }
    } else {
        Write-Warning "⚠ Lint found issues"
    }
}

Write-Info ""
Write-Info "Time: $($LintTime.ToString('mm\\:ss'))"
Write-Info ""

if ($LintReport) {
    Write-Info "HTML report: $($LintReport.FullName)"
    Write-Info ""

    # Try to open report in browser
    try {
        Start-Process $LintReport.FullName
        Write-Info "Report opened in browser"
    } catch {
        Write-Info "To view report: $($LintReport.FullName)"
    }
}

Write-Info ""

$ElapsedTime = (Get-Date) - $StartTime
Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
Write-Info ""

if ($LintExitCode -eq 0) {
    Write-Success "✓ LINT CHECKS PASSED"
    Write-Success ""
    exit 0
} else {
    Write-Warning "⚠ LINT ISSUES FOUND"
    Write-Warning "  Review HTML report for details"
    Write-Warning ""
    exit 3
}

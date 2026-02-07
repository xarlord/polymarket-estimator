#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Build Gravity Well Android APK

.DESCRIPTION
    Builds debug and release APKs for the Gravity Well game.
    Supports multiple flavors (standard, amazon) and build types (debug, release).

.PARAMETER Flavor
    Build flavor: standard (default) or amazon

.PARAMETER BuildType
    Build type: debug (default) or release

.PARAMETER NoDaemon
    Run Gradle without daemon (slower but cleaner)

.EXAMPLE
    .\build.ps1
    Builds standard debug APK

.EXAMPLE
    .\build.ps1 -Flavor amazon -BuildType release
    Builds amazon release APK

.EXAMPLE
    .\build.ps1 -NoDaemon
    Builds standard debug APK without Gradle daemon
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
    [switch]$NoDaemon
)

$ErrorActionPreference = "Stop"
$StartTime = Get-Date

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  GRAVITY WELL - BUILD SCRIPT" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Flavor:     $Flavor" -ForegroundColor Cyan
Write-Host "Build Type: $BuildType" -ForegroundColor Cyan
Write-Host ""

# Change to simpleGame directory
$ScriptDir = $PSScriptRoot
$ProjectRoot = Split-Path -Parent (Split-Path -Parent $ScriptDir)
$GameDir = Join-Path $ProjectRoot "simpleGame"

if (-not (Test-Path $GameDir)) {
    Write-Host "ERROR: Directory not found: $GameDir" -ForegroundColor Red
    Write-Host "Script location: $ScriptDir" -ForegroundColor Cyan
    Write-Host "Project root: $ProjectRoot" -ForegroundColor Cyan
    exit 1
}

Set-Location $GameDir
Write-Host "Working directory: $GameDir" -ForegroundColor Cyan
Write-Host ""

# Check Java version
Write-Host "Checking Java version..." -ForegroundColor Cyan
try {
    $JavaVersion = java -version 2>&1 | Select-Object -First 1
    Write-Host "Found: $JavaVersion" -ForegroundColor Green

    if ($JavaVersion -notmatch "17") {
        Write-Host "WARNING: Java 17 is recommended. You may have: $JavaVersion" -ForegroundColor Yellow
    }
} catch {
    Write-Host "ERROR: Java not found. Please install Java 17." -ForegroundColor Red
    exit 1
}

# Check Gradle wrapper
Write-Host ""
Write-Host "Checking Gradle wrapper..." -ForegroundColor Cyan
if (-not (Test-Path "gradlew.bat")) {
    Write-Host "ERROR: gradlew.bat not found in $GameDir" -ForegroundColor Red
    exit 1
}
Write-Host "Gradle wrapper found" -ForegroundColor Green

# Construct Gradle task name
$FlavorCapital = (Get-Culture).TextInfo.ToTitleCase($Flavor)
$GradleTask = "assemble${FlavorCapital}${BuildTypeCapital}"

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  BUILDING APK" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Task: $GradleTask" -ForegroundColor Cyan
Write-Host ""

# Construct Gradle command
$GradleArgs = @("$GradleTask", "--stacktrace")

if ($NoDaemon) {
    $GradleArgs += "--no-daemon"
}

# Run Gradle build
$BuildExitCode = 0
try {
    Write-Host "Running: .\gradlew.bat $GradleArgs" -ForegroundColor Cyan
    Write-Host ""

    & .\gradlew.bat $GradleArgs
    $BuildExitCode = $LASTEXITCODE

    Write-Host ""
} catch {
    Write-Host "ERROR: Gradle build failed" -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
    $BuildExitCode = 1
}

# Check build result
if ($BuildExitCode -eq 0) {
    Write-Host ""
    Write-Host "==========================================" -ForegroundColor Green
    Write-Host "  BUILD SUCCESSFUL" -ForegroundColor Green
    Write-Host "==========================================" -ForegroundColor Green
    Write-Host ""

    # Find and display APK location
    $ApkPattern = "app\build\outputs\apk\$Flavor\$BuildType\*.apk"
    $ApkFiles = Get-ChildItem -Path $ApkPattern -ErrorAction SilentlyContinue

    if ($ApkFiles) {
        Write-Host "APK(s) built:" -ForegroundColor Green
        foreach ($Apk in $ApkFiles) {
            $ApkSize = [math]::Round($Apk.Length / 1MB, 2)
            Write-Host "  - $($Apk.Name) ($ApkSize MB)" -ForegroundColor Green
            Write-Host "    Location: $($Apk.FullName)" -ForegroundColor Cyan
        }
        Write-Host ""
    } else {
        Write-Host "WARNING: APK file not found at expected location: $ApkPattern" -ForegroundColor Yellow
    }

    # Calculate elapsed time
    $ElapsedTime = (Get-Date) - $StartTime
    $TimeStr = $ElapsedTime.ToString('mm\\:ss')
    Write-Host "Total time: $TimeStr" -ForegroundColor Cyan
    Write-Host ""

    exit 0
} else {
    Write-Host ""
    Write-Host "==========================================" -ForegroundColor Red
    Write-Host "  BUILD FAILED" -ForegroundColor Red
    Write-Host "==========================================" -ForegroundColor Red
    Write-Host ""

    # Calculate elapsed time
    $ElapsedTime = (Get-Date) - $StartTime
    $TimeStr = $ElapsedTime.ToString('mm\\:ss')
    Write-Host "Total time: $TimeStr" -ForegroundColor Cyan
    Write-Host ""

    exit 1
}

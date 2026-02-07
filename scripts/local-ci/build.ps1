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
Write-Info "  GRAVITY WELL - BUILD SCRIPT"
Write-Info "=========================================="
Write-Info ""
Write-Info "Flavor:     $Flavor"
Write-Info "Build Type: $BuildType"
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

# Check Java version
Write-Info "Checking Java version..."
try {
    $JavaVersion = java -version 2>&1 | Select-Object -First 1
    Write-Info "Found: $JavaVersion"

    if ($JavaVersion -notmatch "17") {
        Write-Warning "WARNING: Java 17 is recommended. You may have: $JavaVersion"
    }
} catch {
    Write-Error "ERROR: Java not found. Please install Java 17."
    exit 1
}

# Check Gradle wrapper
Write-Info ""
Write-Info "Checking Gradle wrapper..."
if (-not (Test-Path "gradlew.bat")) {
    Write-Error "ERROR: gradlew.bat not found in $GameDir"
    exit 1
}
Write-Success "✓ Gradle wrapper found"

# Construct Gradle task name
$FlavorCapital = (Get-Culture).TextInfo.ToTitleCase($Flavor)
$BuildTypeCapital = (Get-Culture).TextInfo.ToTitleCase($BuildType)
$GradleTask = "assemble${FlavorCapital}${BuildTypeCapital}"

Write-Info ""
Write-Info "=========================================="
Write-Info "  BUILDING APK"
Write-Info "=========================================="
Write-Info "Task: $GradleTask"
Write-Info ""

# Construct Gradle command
$GradleArgs = @("$GradleTask", "--stacktrace")

if ($NoDaemon) {
    $GradleArgs += "--no-daemon"
}

# Run Gradle build
$BuildExitCode = 0
try {
    Write-Info "Running: .\gradlew.bat $GradleArgs"
    Write-Info ""

    & .\gradlew.bat $GradleArgs
    $BuildExitCode = $LASTEXITCODE

    Write-Info ""
} catch {
    Write-Error "ERROR: Gradle build failed"
    Write-Error $_.Exception.Message
    $BuildExitCode = 1
}

# Check build result
if ($BuildExitCode -eq 0) {
    Write-Success ""
    Write-Success "=========================================="
    Write-Success "  BUILD SUCCESSFUL"
    Write-Success "=========================================="
    Write-Success ""

    # Find and display APK location
    $ApkPattern = "app\build\outputs\apk\$Flavor\$BuildType\*.apk"
    $ApkFiles = Get-ChildItem -Path $ApkPattern -ErrorAction SilentlyContinue

    if ($ApkFiles) {
        Write-Success "APK(s) built:"
        foreach ($Apk in $ApkFiles) {
            $ApkSize = [math]::Round($Apk.Length / 1MB, 2)
            $ApkName = $Apk.Name
            $ApkPath = $Apk.FullName
            Write-Success "  - $ApkName ($ApkSize MB)"
            Write-Info "    Location: $ApkPath"
        }
        Write-Success ""
    } else {
        Write-Warning "WARNING: APK file not found at expected location: $ApkPattern"
    }

    # Calculate elapsed time
    $ElapsedTime = (Get-Date) - $StartTime
    $TimeStr = $ElapsedTime.ToString('mm\:ss')
    Write-Info "Total time: $TimeStr"
    Write-Success ""

    exit 0
} else {
    Write-Error ""
    Write-Error "=========================================="
    Write-Error "  BUILD FAILED"
    Write-Error "=========================================="
    Write-Error ""

    # Calculate elapsed time
    $ElapsedTime = (Get-Date) - $StartTime
    $TimeStr = $ElapsedTime.ToString('mm\:ss')
    Write-Info "Total time: $TimeStr"
    Write-Error ""

    exit 1
}

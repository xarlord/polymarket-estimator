#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Install Dependencies for Local CI/CD Scripts

.DESCRIPTION
    Installs Java 17 and Android Studio (with SDK) using Chocolatey.
    Requires Administrator privileges.

.EXAMPLE
    .\install-dependencies.ps1

.NOTES
    Requires Administrator rights. Run PowerShell as Administrator.
#>

[CmdletBinding()]
param()

# Color output functions
function Write-Success {
    $host.UI.RawUI.ForegroundColor = "Green"
    Write-Output $args
    $host.UI.RawUI.ForegroundColor = "White"
}

function Write-Info {
    $host.UI.RawUI.ForegroundColor = "Cyan"
    Write-Output $args
    $host.UI.RawUI.ForegroundColor = "White"
}

function Write-Warning {
    $host.UI.RawUI.ForegroundColor = "Yellow"
    Write-Output $args
    $host.UI.RawUI.ForegroundColor = "White"
}

function Write-Error-Color {
    $host.UI.RawUI.ForegroundColor = "Red"
    Write-Output $args
    $host.UI.RawUI.ForegroundColor = "White"
}

# Script starts here
$ErrorActionPreference = "Stop"

Write-Info "=========================================="
Write-Info "  DEPENDENCY INSTALLATION"
Write-Info "=========================================="
Write-Info ""
Write-Info "This script will install:"
Write-Info "  1. Java 17 (Eclipse Temurin)"
Write-Info "  2. Android Studio (includes Android SDK)"
Write-Info ""
Write-Warning "Requires Administrator privileges"
Write-Info ""

# Check if running as Administrator
$IsAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

if (-not $IsAdmin) {
    Write-Error-Color "ERROR: This script requires Administrator privileges"
    Write-Info ""
    Write-Info "Please:"
    Write-Info "  1. Close this window"
    Write-Info "  2. Open PowerShell as Administrator"
    Write-Info "  3. Run this script again"
    Write-Info ""

    # Offer to restart as Admin
    $Response = Read-Host "Would you like to attempt restart as Administrator? (y/n)"
    if ($Response -eq 'y' -or $Response -eq 'Y') {
        try {
            Start-Process powershell.exe -ArgumentList "-NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`"" -Verb RunAs
            Write-Success "Restarting as Administrator..."
            exit 0
        }
        catch {
            Write-Error-Color "Failed to restart as Administrator"
            exit 1
        }
    }

    exit 1
}

Write-Success "Running as Administrator"
Write-Info ""

# Check Chocolatey
Write-Info "Checking for Chocolatey..."
$ChocoInstalled = $false

try {
    $ChocoVersion = choco --version 2>$null
    if ($?) {
        $ChocoInstalled = $true
        Write-Success "Chocolatey found: $ChocoVersion"
    }
}
catch {
    # Chocolatey not found
}

if (-not $ChocoInstalled) {
    Write-Warning "Chocolatey not found"
    Write-Info ""

    $Response = Read-Host "Install Chocolatey? (y/n)"
    if ($Response -eq 'y' -or $Response -eq 'Y') {
        Write-Info "Installing Chocolatey..."

        try {
            Set-ExecutionPolicy Bypass -Scope Process -Force
            [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072
            $InstallScript = ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))
            Invoke-Expression $InstallScript
            Write-Success "Chocolatey installed"
            Write-Info ""
            Write-Warning "Please close this window and run the script again"
            exit 0
        }
        catch {
            Write-Error-Color "Failed to install Chocolatey"
            Write-Info "See INSTALL_DEPENDENCIES.md for manual installation"
            exit 1
        }
    }
    else {
        Write-Error-Color "Chocolatey is required for automated installation"
        Write-Info "See INSTALL_DEPENDENCIES.md for manual installation"
        exit 1
    }
}

Write-Info ""

# Install Java 17
Write-Info "=========================================="
Write-Info "  Installing Java 17"
Write-Info "=========================================="
Write-Info ""

$JavaInstalled = $false

try {
    $JavaVersion = java -version 2>&1 | Select-Object -First 1
    if ($JavaVersion -match "17") {
        Write-Success "Java 17 already installed: $JavaVersion"
        $JavaInstalled = $true
    }
}
catch {
    # Java not found
}

if (-not $JavaInstalled) {
    Write-Info "Installing Eclipse Temurin 17 (OpenJDK)..."

    try {
        choco install temurin17 -y
        Write-Success "Java 17 installed"
    }
    catch {
        Write-Error-Color "Failed to install Java 17"
        Write-Info "You can install it manually from: https://adoptium.net/"
        exit 1
    }
}

Write-Info ""

# Install Android Studio
Write-Info "=========================================="
Write-Info "  Installing Android Studio"
Write-Info "=========================================="
Write-Info ""

$AndroidStudioInstalled = Test-Path "$env:LOCALAPPDATA\Android\Sdk"

if ($AndroidStudioInstalled) {
    Write-Success "Android SDK already found"
}
else {
    Write-Warning "Android Studio will be installed (includes SDK)"
    Write-Info "Note: This will take a while and requires ~2GB download"
    Write-Info ""

    $Response = Read-Host "Continue with Android Studio installation? (y/n)"
    if ($Response -eq 'y' -or $Response -eq 'Y') {
        Write-Info "Installing Android Studio..."
        Write-Info "This may take 10-20 minutes..."
        Write-Info ""

        try {
            choco install androidstudio -y
            Write-Success "Android Studio installed"
            Write-Info ""
            Write-Info "IMPORTANT: Complete the setup:"
            Write-Info "  1. Launch Android Studio"
            Write-Info "  2. Complete the setup wizard"
            Write-Info "  3. Let it download SDK Platform 34 and build tools"
            Write-Info "  4. Then close Android Studio"
        }
        catch {
            Write-Error-Color "Failed to install Android Studio"
            Write-Info "You can install it manually from: https://developer.android.com/studio"
            exit 1
        }
    }
    else {
        Write-Warning "Skipping Android Studio installation"
        Write-Info "You can install it later. See INSTALL_DEPENDENCIES.md"
    }
}

Write-Info ""

# Summary
Write-Info "=========================================="
Write-Info "  INSTALLATION SUMMARY"
Write-Info "=========================================="
Write-Info ""

Write-Success "Java 17 installed"
Write-Success "Android Studio installed"

Write-Info ""
Write-Warning "IMPORTANT: Next Steps"
Write-Info ""
Write-Info "1. Close all terminal windows"
Write-Info "2. Restart your computer (recommended)"
Write-Info "3. Open a new terminal"
Write-Info "4. Verify installations:"
Write-Info "   java -version"
Write-Info "   adb version"
Write-Info ""
Write-Info "5. Run build script to test:"
Write-Info "   cd C:\Users\plner\AndroidStudioProjects\gravityWell\GravityWell\simpleGame"
Write-Info "   ..\scripts\local-ci\build.ps1"
Write-Info ""

Write-Success "Installation complete!"
Write-Success ""

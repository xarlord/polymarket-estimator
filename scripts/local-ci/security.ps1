#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Run Security Vulnerability Scan with Trivy

.DESCRIPTION
    Scans the Gravity Well project for security vulnerabilities using Trivy.
    Auto-installs Trivy if not present (with user confirmation).

.PARAMETER AutoInstall
    Automatically install Trivy if not found (skips confirmation)

.PARAMETER OutputFormat
    Output format: table (default) or sarif

.PARAMETER FailOnVulnerabilities
    Fail script if critical vulnerabilities are found

.EXAMPLE
    .\security.ps1
    Run security scan with table output

.EXAMPLE
    .\security.ps1 -AutoInstall -FailOnVulnerabilities
    Auto-install Trivy and fail on critical vulnerabilities
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory=$false)]
    [switch]$AutoInstall,

    [Parameter(Mandatory=$false)]
    [ValidateSet('table', 'sarif')]
    [string]$OutputFormat = "table",

    [Parameter(Mandatory=$false)]
    [switch]$FailOnVulnerabilities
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
Write-Info "  GRAVITY WELL - SECURITY SCAN"
Write-Info "=========================================="
Write-Info ""

# Change to script directory
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = Split-Path -Parent $ScriptDir

# Scan the simpleGame directory
$TargetDir = Join-Path $ProjectRoot "simpleGame"

if (-not (Test-Path $TargetDir)) {
    Write-Error "ERROR: Directory not found: $TargetDir"
    exit 1
}

Write-Info "Target directory: $TargetDir"
Write-Info ""

# Check if Trivy is installed
Write-Info "Checking for Trivy installation..."
$TrivyInstalled = $false

try {
    $TrivyVersion = trivy --version 2>&1
    if ($LASTEXITCODE -eq 0) {
        $TrivyInstalled = $true
        Write-Success "✓ Trivy found: $TrivyVersion"
    }
} catch {
    # Trivy not found
}

if (-not $TrivyInstalled) {
    Write-Warning "⚠ Trivy is not installed"
    Write-Info ""
    Write-Info "Trivy is a security vulnerability scanner for containers, file systems, and Git repositories."
    Write-Info ""

    $InstallTrivy = $false
    if ($AutoInstall) {
        $InstallTrivy = $true
    } else {
        $Response = Read-Host "Would you like to install Trivy? (y/n)"
        if ($Response -eq 'y' -or $Response -eq 'Y') {
            $InstallTrivy = $true
        }
    }

    if ($InstallTrivy) {
        Write-Info ""
        Write-Info "Installing Trivy..."

        # Detect OS
        $IsWindows = $PSVersionTable.PSVersion.Major -ge 6 ? $IsWindows : ([Environment]::OSVersion.Platform -eq "Win32N")

        if ($IsWindows) {
            # Install Trivy on Windows using Chocolatey or manual download
            if (Get-Command choco -ErrorAction SilentlyContinue) {
                Write-Info "Using Chocolatey to install Trivy..."
                choco install trivy -y
                if ($LASTEXITCODE -eq 0) {
                    Write-Success "✓ Trivy installed via Chocolatey"
                    $TrivyInstalled = $true
                }
            } else {
                Write-Error "ERROR: Chocolatey not found. Please install Trivy manually:"
                Write-Info "  1. Download: https://github.com/aquasecurity/trivy/releases"
                Write-Info "  2. Extract and add to PATH"
                Write-Info "  3. Or install Chocolatey: https://chocolatey.org/install"
                exit 1
            }
        } else {
            # Install Trivy on Linux/macOS
            Write-Info "Downloading and installing Trivy..."
            curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
            if ($LASTEXITCODE -eq 0) {
                Write-Success "✓ Trivy installed"
                $TrivyInstalled = $true
            } else {
                # Try with sudo
                sudo curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin
                if ($LASTEXITCODE -eq 0) {
                    Write-Success "✓ Trivy installed (with sudo)"
                    $TrivyInstalled = $true
                } else {
                    Write-Error "ERROR: Failed to install Trivy"
                    exit 1
                }
            }
        }

        # Refresh PATH
        $env:PATH = [System.Environment]::GetEnvironmentVariable("Path","Machine") + ";" + [System.Environment]::GetEnvironmentVariable("Path","User")
    } else {
        Write-Warning "Skipping security scan (Trivy not installed)"
        Write-Info ""
        Write-Info "To install Trivy manually:"
        Write-Info "  Windows: choco install trivy"
        Write-Info "  Linux/macOS: curl -sfL https://raw.githubusercontent.com/aquasecurity/trivy/main/contrib/install.sh | sh -s -- -b /usr/local/bin"
        exit 0
    }
}

if ($TrivyInstalled) {
    Write-Info ""

    # Create output directory
    $OutputDir = Join-Path $ProjectRoot "build\reports\security"
    if (-not (Test-Path $OutputDir)) {
        New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
    }

    # Construct Trivy command
    $TrivyArgs = @("fs", "--format", $OutputFormat, "--severity", "CRITICAL,HIGH", $TargetDir)

    if ($OutputFormat -eq "sarif") {
        $SarifOutput = Join-Path $OutputDir "trivy-results.sarif"
        $TrivyArgs += @("--output", $SarifOutput)
        Write-Info "=========================================="
        Write-Info "  RUNNING SECURITY SCAN"
        Write-Info "=========================================="
        Write-Info ""
        Write-Info "Command: trivy fs --format sarif --output $SarifOutput $TargetDir"
        Write-Info ""
    } else {
        Write-Info "=========================================="
        Write-Info "  RUNNING SECURITY SCAN"
        Write-Info "=========================================="
        Write-Info ""
        Write-Info "Command: trivy fs --format table $TargetDir"
        Write-Info ""
    }

    # Run Trivy
    $ScanExitCode = 0
    try {
        & trivy $TrivyArgs
        $ScanExitCode = $LASTEXITCODE
        Write-Info ""
    } catch {
        Write-Error "ERROR: Trivy scan failed"
        Write-Error $_.Exception.Message
        $ScanExitCode = 1
    }

    # Process results
    Write-Info "=========================================="
    Write-Info "  SCAN RESULTS"
    Write-Info "=========================================="
    Write-Info ""

    if ($ScanExitCode -eq 0) {
        Write-Success "✓ No critical or high vulnerabilities found"
        Write-Success ""

        if ($OutputFormat -eq "sarif") {
            Write-Info "SARIF report: $SarifOutput"
        }
    } else {
        Write-Warning "⚠ Vulnerabilities detected"

        if ($FailOnVulnerabilities) {
            Write-Error ""
            Write-Error "✗ FAIL: Critical/high vulnerabilities found"
            Write-Error "  Review the output above for details"
            Write-Error ""

            $ElapsedTime = (Get-Date) - $StartTime
            Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
            Write-Error ""

            exit 5
        } else {
            Write-Info ""
            Write-Info "Recommendations:"
            Write-Info "  1. Review vulnerabilities above"
            Write-Info "  2. Update dependencies to patched versions"
            Write-Info "  3. Re-run scan to verify fixes"
        }
    }

    Write-Info ""

    $ElapsedTime = (Get-Date) - $StartTime
    Write-Info "Total time: $($ElapsedTime.ToString('mm\\:ss'))"
    Write-Success ""

    exit 0
}

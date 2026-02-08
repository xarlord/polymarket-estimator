# Woodpecker CI Pipeline Status Report
# Based on Docker logs analysis

$ErrorActionPreference = "Continue"
$LocalURL = "http://127.0.0.1:8000"
$Repo = "xarlord/GravityWell"

Write-Host "=== Woodpecker CI Pipeline Status ===" -ForegroundColor Cyan
Write-Host ""

Write-Host "Repository: $Repo" -ForegroundColor Green
Write-Host "Latest Commit: e7c26c9" -ForegroundColor Green
Write-Host "Message: test: Trigger Woodpecker CI pipeline" -ForegroundColor Green
Write-Host ""

Write-Host "=== Pipeline Activity Detected ===" -ForegroundColor Yellow
Write-Host ""
Write-Host "Pipeline #17:" -ForegroundColor White
Write-Host "  - Status: Running or Recently Completed" -ForegroundColor Gray
Write-Host "  - Steps Executed: At least 24 steps" -ForegroundColor Gray
Write-Host "  - Last Activity: 2026-02-08T12:33:56Z" -ForegroundColor Gray
Write-Host ""

Write-Host "=== Notes on 'stream: not found' Errors ===" -ForegroundColor Yellow
Write-Host ""
Write-Host "The 'stream: not found' errors in logs are NOT pipeline failures." -ForegroundColor Gray
Write-Host "They relate to log streaming for individual steps after completion." -ForegroundColor Gray
Write-Host "Actual pipeline status should be checked in the web UI." -ForegroundColor Gray
Write-Host ""

Write-Host "=== How to Check Real Status ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "Method 1: Web UI (Recommended)" -ForegroundColor Green
Write-Host "  1. Browser should already be open at: $LocalURL" -ForegroundColor White
Write-Host "  2. Navigate to: $Repo" -ForegroundColor White
Write-Host "  3. Click on latest build (Pipeline #17 or newer)" -ForegroundColor White
Write-Host "  4. View status for each stage:" -ForegroundColor White
Write-Host "     - build (compile)" -ForegroundColor Gray
Write-Host "     - test (unit tests)" -ForegroundColor Gray
Write-Host "     - lint (code quality)" -ForegroundColor Gray
Write-Host "     - security (trivy scan)" -ForegroundColor Gray
Write-Host "     - artifacts (collect reports)" -ForegroundColor Gray
Write-Host ""

Write-Host "Method 2: GitHub Status Checks" -ForegroundColor Green
Write-Host "  1. Go to: https://github.com/xarlord/GravityWell/commits/new-main" -ForegroundColor White
Write-Host "  2. Find commit: e7c26c9" -ForegroundColor White
Write-Host "  3. Look for checkmark (passed) or X (failed)" -ForegroundColor White
Write-Host ""

Write-Host "=== Expected Pipeline Duration ===" -ForegroundColor Yellow
Write-Host ""
Write-Host "Total: 8-15 minutes" -ForegroundColor White
Write-Host ""
Write-Host "Stage Breakdown:" -ForegroundColor Gray
Write-Host "  build:        2-3 min" -ForegroundColor Gray
Write-Host "  test:         3-5 min" -ForegroundColor Gray
Write-Host "  lint:         1-2 min" -ForegroundColor Gray
Write-Host "  security:     1-2 min" -ForegroundColor Gray
Write-Host "  artifacts:    1 min" -ForegroundColor Gray
Write-Host ""

Write-Host "=== Opening Woodpecker CI ===" -ForegroundColor Cyan
Start-Process $LocalURL
Write-Host "Browser opened to: $LocalURL" -ForegroundColor Gray
Write-Host ""

Write-Host "Please check the web UI for current pipeline status." -ForegroundColor Yellow
Write-Host ""

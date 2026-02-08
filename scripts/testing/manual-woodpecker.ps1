# Manual Woodpecker CI Trigger Guide
Write-Host "=== Manual Woodpecker CI Pipeline Trigger ===" -ForegroundColor Cyan
Write-Host ""

Write-Host "STEP 1: Open Woodpecker CI" -ForegroundColor Yellow
Write-Host "  URL: http://localhost:8000" -ForegroundColor White
Write-Host ""

Write-Host "STEP 2: Login (if not already logged in)" -ForegroundColor Yellow
Write-Host "  - Click 'Login' button" -ForegroundColor White
Write-Host "  - Choose 'GitHub' authentication" -ForegroundColor White
Write-Host "  - Authorize Woodpecker access to your GitHub account" -ForegroundColor White
Write-Host ""

Write-Host "STEP 3: Activate Repository" -ForegroundColor Yellow
Write-Host "  - Find 'xarlord/GravityWell' in repository list" -ForegroundColor White
Write-Host "  - Click 'Activate' or 'Enable' button" -ForegroundColor White
Write-Host ""

Write-Host "STEP 4: Trigger Build" -ForegroundColor Yellow
Write-Host "  - Click on 'xarlord/GravityWell' repository" -ForegroundColor White
Write-Host "  - Click 'New Build' button" -ForegroundColor White
Write-Host "  - Select branch: new-main" -ForegroundColor White
Write-Host "  - Click 'Start' or 'Run'" -ForegroundColor White
Write-Host ""

Write-Host "STEP 5: Monitor Pipeline" -ForegroundColor Yellow
Write-Host "  - Watch stages execute in real-time" -ForegroundColor White
Write-Host "  - Click on each stage to view logs" -ForegroundColor White
Write-Host "  - Wait for all stages to complete (~10-15 minutes)" -ForegroundColor White
Write-Host ""

Write-Host "Expected Stages:" -ForegroundColor Cyan
Write-Host "  1. build        (~2-3 min)  - Compile APK" -ForegroundColor Gray
Write-Host "  2. test         (~3-5 min)  - Unit tests + Coverage" -ForegroundColor Gray
Write-Host "  3. lint         (~1-2 min)  - Android lint" -ForegroundColor Gray
Write-Host "  4. security     (~1-2 min)  - Trivy scan" -ForegroundColor Gray
Write-Host "  5. artifacts    (~1 min)    - Collect reports" -ForegroundColor Gray
Write-Host ""

Write-Host "Opening Woodpecker CI now..." -ForegroundColor Green
Start-Process "http://localhost:8000"
Write-Host ""

Write-Host "Ready! Follow the steps above to trigger the pipeline manually." -ForegroundColor Green
Write-Host ""

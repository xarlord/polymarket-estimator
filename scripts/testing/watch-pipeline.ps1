# Woodpecker CI Pipeline Watcher
$ErrorActionPreference = "Continue"

Write-Host "=== Woodpecker CI Pipeline Monitor ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "Pipeline: #14" -ForegroundColor Green
Write-Host "Repository: xarlord/GravityWell" -ForegroundColor Green
Write-Host "Commit: e7c26c9" -ForegroundColor Green
Write-Host ""

Write-Host "Opening Woodpecker CI..." -ForegroundColor Yellow
Start-Process "https://pepe-pc.tail5e0de4.ts.net"
Write-Host ""

Write-Host "Expected Timeline (~8-15 min):" -ForegroundColor Yellow
Write-Host "  1. build (2-3 min) - Compile APK" -ForegroundColor Gray
Write-Host "  2. test (3-5 min) - Unit tests + Coverage" -ForegroundColor Gray
Write-Host "  3. lint (1-2 min) - Android lint" -ForegroundColor Gray
Write-Host "  4. security (1-2 min) - Trivy scan" -ForegroundColor Gray
Write-Host "  5. artifacts (1 min) - Collect reports" -ForegroundColor Gray
Write-Host ""

Write-Host "Monitoring started... Press Ctrl+C to stop" -ForegroundColor Gray
Write-Host ""

$startTime = Get-Date

for ($i = 0; $i -lt 120; $i++) {
    $elapsed = [math]::Round(((Get-Date) - $startTime).TotalMinutes, 1)

    $logs = docker logs --tail 20 woodpecker-server 2>&1
    $activity = $logs | Select-String -Pattern "gravitywell|GravityWell" | Select-Object -Last 3

    if ($activity.Count -gt 0) {
        Write-Host "[$elapsed min]" -NoNewline -ForegroundColor Cyan
        foreach ($line in $activity) {
            $str = $line.ToString()
            if ($str -match "error|Error|fail") {
                Write-Host " ERROR" -ForegroundColor Red
            } elseif ($str -match "success|Success") {
                Write-Host " SUCCESS" -ForegroundColor Green
            } else {
                Write-Host " running" -ForegroundColor Gray
            }
        }
    } else {
        Write-Host "`r[$elapsed min] Checking... $i   " -NoNewline -ForegroundColor Gray
    }

    if ($elapsed -gt 20) {
        Write-Host ""
        Write-Host "Running for > 20 min. Check web UI." -ForegroundColor Yellow
        break
    }

    Start-Sleep -Seconds 5
}

Write-Host ""
Write-Host "Check: https://pepe-pc.tail5e0de4.ts.net" -ForegroundColor Cyan
Write-Host ""

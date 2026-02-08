# Woodpecker CI Pipeline Monitor
param(
    [int]$Interval = 10,
    [int]$MaxAttempts = 60,
    [string]$Server = "http://localhost:8000"
)

$ErrorActionPreference = "Continue"

Write-Host "=== Woodpecker CI Pipeline Monitor ===" -ForegroundColor Cyan
Write-Host "Server: $Server"
Write-Host "Interval: $Interval seconds"
Write-Host ""

# Open Woodpecker UI
Write-Host "Opening Woodpecker CI web interface..." -ForegroundColor Yellow
Start-Process $Server
Write-Host "Browser opened to $Server"
Write-Host ""

# Show webhook instructions
Write-Host "=== GitHub Webhook Required ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "The pipeline needs a GitHub webhook to trigger automatically." -ForegroundColor Yellow
Write-Host ""
Write-Host "To configure:" -ForegroundColor White
Write-Host "1. Go to: https://github.com/xarlord/GravityWell/settings/hooks"
Write-Host "2. Click Add webhook"
Write-Host "3. Payload URL: http://localhost:9000/github/webhook"
Write-Host "4. Content type: application/json"
Write-Host "5. Events: Pushes, Pull requests"
Write-Host ""

# Show latest commit
$commit = git log -1 --oneline 2>$null
if ($?) {
    Write-Host "Latest commit: $commit" -ForegroundColor Green
}
Write-Host ""

# Monitoring loop
Write-Host "=== Monitoring Pipeline ===" -ForegroundColor Cyan
Write-Host "Press Ctrl+C to stop"
Write-Host ""

$attempt = 0
while ($attempt -lt $MaxAttempts) {
    $attempt++
    $timestamp = Get-Date -Format "HH:mm:ss"

    # Check server logs
    $logs = docker logs --tail 5 woodpecker-server 2>&1
    if ($logs -match "gravitywell|GravityWell|pipeline|build") {
        Write-Host "[$timestamp] Pipeline activity detected!" -ForegroundColor Green
        Write-Host $logs
        Write-Host ""
        break
    }

    # Check agent logs
    $agentLogs = docker logs --tail 5 woodpecker-agent 2>&1
    if ($agentLogs -match "pipeline|executing|running") {
        Write-Host "[$timestamp] Agent processing jobs!" -ForegroundColor Green
        Write-Host $agentLogs
        Write-Host ""
        break
    }

    Write-Host "[$timestamp] Checking... ($attempt/$MaxAttempts)" -ForegroundColor Gray
    Start-Sleep -Seconds $Interval
}

if ($attempt -ge $MaxAttempts) {
    Write-Host ""
    Write-Host "=== Timeout ===" -ForegroundColor Yellow
    Write-Host "No activity detected. Check Woodpecker UI at $Server" -ForegroundColor Red
    Write-Host ""
} else {
    Write-Host "=== Pipeline Started! ===" -ForegroundColor Green
    Write-Host "Monitor progress at: $Server" -ForegroundColor Cyan
    Write-Host ""
}

# Woodpecker CI Autonomous Monitoring
# Based on MONITORING_GUIDE.md - Polling-based monitoring

param(
    [int]$Interval = 5,
    [int]$MaxAttempts = 60,
    [string]$TailscaleURL = "https://pepe-pc.tail5e0de4.ts.net",
    [string]$LocalURL = "http://localhost:8000"
)

$ErrorActionPreference = "Continue"

Write-Host "=== Woodpecker CI Autonomous Monitor ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "How Woodpecker Works:" -ForegroundColor Yellow
Write-Host "  1. GitHub webhook -> Woodpecker Server" -ForegroundColor Gray
Write-Host "  2. Server queues job" -ForegroundColor Gray
Write-Host "  3. Agent polls every 3 seconds -> picks up job" -ForegroundColor Gray
Write-Host "  4. Pipeline runs -> logs sent to server" -ForegroundColor Gray
Write-Host "  5. Server updates GitHub status" -ForegroundColor Gray
Write-Host ""

# Get latest commit
$commitHash = git log -1 --format=%H 2>$null
$commitMessage = git log -1 --format=%s 2>$null
Write-Host "Latest Commit:" -ForegroundColor Cyan
Write-Host "  Hash: $commitHash" -ForegroundColor White
Write-Host "  Message: $commitMessage" -ForegroundColor White
Write-Host ""

# Open web UI
Write-Host "Opening Woodpecker CI Web UI..." -ForegroundColor Yellow
Start-Process $TailscaleURL
Start-Process $LocalURL
Write-Host "  Tailscale: $TailscaleURL" -ForegroundColor Gray
Write-Host "  Local: $LocalURL" -ForegroundColor Gray
Write-Host ""

# Check if webhook is configured
Write-Host "=== Checking Repository Status ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "According to MONITORING_GUIDE.md:" -ForegroundColor Yellow
Write-Host "  GitHub webhook: Should be configured" -ForegroundColor Gray
Write-Host "  Repository: xarlord/GravityWell" -ForegroundColor Gray
Write-Host "  Branch: new-main" -ForegroundColor Gray
Write-Host ""

Write-Host "If pipeline hasn't started:" -ForegroundColor Yellow
Write-Host "  1. Open Woodpecker UI (browser opened)" -ForegroundColor White
Write-Host "  2. Login with GitHub" -ForegroundColor White
Write-Host "  3. Activate 'xarlord/GravityWell' repository" -ForegroundColor White
Write-Host "  4. Click 'New Build' if needed" -ForegroundColor White
Write-Host ""

# Monitoring loop
Write-Host "=== Autonomous Monitoring ===" -ForegroundColor Cyan
Write-Host "Monitoring for pipeline activity..." -ForegroundColor Gray
Write-Host "Checking every $Interval seconds (max $MaxAttempts attempts)" -ForegroundColor Gray
Write-Host "Press Ctrl+C to stop" -ForegroundColor Gray
Write-Host ""

$attempt = 0
$buildDetected = $false

while (-not $buildDetected -and $attempt -lt $MaxAttempts) {
    $attempt++
    $timestamp = Get-Date -Format "HH:mm:ss"

    # Check server logs for pipeline activity
    $logs = docker logs --tail 10 woodpecker-server 2>&1

    # Look for pipeline-related activity
    if ($logs -match "gravitywell|GravityWell|xarlord") {
        Write-Host "[$timestamp] Repository activity detected!" -ForegroundColor Green
        $buildDetected = $true
    }

    # Check agent logs for job execution
    $agentLogs = docker logs --tail 10 woodpecker-agent 2>&1
    if ($agentLogs -match "executing|pipeline|build") {
        Write-Host "[$timestamp] Agent is processing a job!" -ForegroundColor Green
        $buildDetected = $true
    }

    if (-not $buildDetected) {
        Write-Host "[$timestamp] Waiting for pipeline... ($attempt/$MaxAttempts)" -ForegroundColor Gray
    }

    Start-Sleep -Seconds $Interval
}

Write-Host ""
if ($buildDetected) {
    Write-Host "=== Pipeline Detected! ===" -ForegroundColor Green
    Write-Host ""
    Write-Host "Next Steps:" -ForegroundColor Yellow
    Write-Host "  1. Open Woodpecker UI: $TailscaleURL" -ForegroundColor White
    Write-Host "  2. Navigate to: xarlord/GravityWell" -ForegroundColor White
    Write-Host "  3. View real-time logs for each stage" -ForegroundColor White
    Write-Host "  4. Wait for completion (~10-15 minutes)" -ForegroundColor White
    Write-Host ""
    Write-Host "Expected Stages:" -ForegroundColor Cyan
    Write-Host "  build (2-3 min) -> test (3-5 min) -> lint (1-2 min) ->" -ForegroundColor Gray
    Write-Host "  security (1-2 min) -> artifacts (1 min)" -ForegroundColor Gray
    Write-Host ""
    Write-Host "You can also check GitHub commit status:" -ForegroundColor Yellow
    Write-Host "  https://github.com/xarlord/GravityWell/commits/new-main" -ForegroundColor White
    Write-Host "  Look for checkmarks next to commit" -ForegroundColor Gray
    Write-Host ""
} else {
    Write-Host "=== Monitoring Timeout ===" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "No pipeline activity detected after $([int]($MaxAttempts * $Interval / 60)) minutes." -ForegroundColor Red
    Write-Host ""
    Write-Host "Possible reasons:" -ForegroundColor Yellow
    Write-Host "  1. Repository not activated in Woodpecker" -ForegroundColor White
    Write-Host "  2. GitHub webhook not configured" -ForegroundColor White
    Write-Host "  3. Webhook URL incorrect (should be: $TailscaleURL/github/webhook)" -ForegroundColor White
    Write-Host ""
    Write-Host "To activate:" -ForegroundColor Yellow
    Write-Host "  1. Open: $TailscaleURL" -ForegroundColor White
    Write-Host "  2. Login with GitHub" -ForegroundColor White
    Write-Host "  3. Click 'Activate' on xarlord/GravityWell" -ForegroundColor White
    Write-Host "  4. Configure webhook at: https://github.com/xarlord/GravityWell/settings/hooks" -ForegroundColor White
    Write-Host "     Payload URL: $TailscaleURL/github/webhook" -ForegroundColor Gray
    Write-Host ""
}

# Keep monitoring if build detected
if ($buildDetected) {
    Write-Host "Continuing to monitor for completion..." -ForegroundColor Cyan
    Write-Host "Press Ctrl+C to stop" -ForegroundColor Gray
    Write-Host ""

    $running = $true
    while ($running) {
        $logs = docker logs --tail 20 woodpecker-server 2>&1
        $timestamp = Get-Date -Format "HH:mm:ss"

        if ($logs -match "success|completed|finished") {
            Write-Host "[$timestamp] Pipeline may have completed!" -ForegroundColor Green
            $running = $false
        }

        Start-Sleep -Seconds 10
    }

    Write-Host ""
    Write-Host "=== Check Results ===" -ForegroundColor Cyan
    Write-Host "  Woodpecker UI: $TailscaleURL" -ForegroundColor White
    Write-Host "  GitHub status: https://github.com/xarlord/GravityWell/commits/new-main" -ForegroundColor White
    Write-Host ""
}

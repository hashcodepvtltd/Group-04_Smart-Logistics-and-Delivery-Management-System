# LogiFlow - Stop All Running Microservices Script

$ports = 8080..8089
Write-Host "Checking for microservice processes on ports 8080 through 8089..." -ForegroundColor Yellow

$stopped = 0
foreach ($port in $ports) {
    $connections = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if ($connections) {
        foreach ($conn in $connections) {
            $pidToKill = $conn.OwningProcess
            if ($pidToKill -and $pidToKill -ne 0) {
                try {
                    $proc = Get-Process -Id $pidToKill -ErrorAction SilentlyContinue
                    if ($proc) {
                        Write-Host "Stopping process '$($proc.ProcessName)' (PID: $pidToKill) listening on port $port..." -ForegroundColor Cyan
                        Stop-Process -Id $pidToKill -Force -ErrorAction SilentlyContinue
                        $stopped++
                    }
                } catch {
                    Write-Host "Could not stop PID $pidToKill: $_" -ForegroundColor Red
                }
            }
        }
    }
}

if ($stopped -eq 0) {
    Write-Host "No microservice processes were running on ports 8080-8089." -ForegroundColor Green
} else {
    Write-Host "Successfully stopped $stopped process(es)." -ForegroundColor Green
}

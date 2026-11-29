# LogiFlow Smart Logistics - Simultaneous Services Health & Smoke Test Suite

Write-Host "=====================================================================" -ForegroundColor Cyan
Write-Host "           LogiFlow Microservices Platform - Health Check            " -ForegroundColor Cyan
Write-Host "=====================================================================" -ForegroundColor Cyan

function Test-PortFast([string]$hostName, [int]$port, [int]$timeoutMs = 250) {
    try {
        $tcp = New-Object System.Net.Sockets.TcpClient
        $iar = $tcp.BeginConnect($hostName, $port, $null, $null)
        $wait = $iar.AsyncWaitHandle.WaitOne($timeoutMs, $false)
        if ($wait) {
            $tcp.EndConnect($iar)
            $tcp.Close()
            return $true
        } else {
            $tcp.Close()
            return $false
        }
    } catch {
        return $false
    }
}

# 1. Backing Infrastructure Check
Write-Host "`n[1/3] Checking Core Infrastructure..." -ForegroundColor Yellow

$infraList = @(
    @{ Name = "MySQL 8.0 (Database)"; Port = 3307 },
    @{ Name = "Keycloak 24 (IAM)"; Port = 8090 },
    @{ Name = "RabbitMQ (Broker AMQP)"; Port = 5672 },
    @{ Name = "RabbitMQ (Management UI)"; Port = 15672 }
)

foreach ($item in $infraList) {
    if (Test-PortFast "127.0.0.1" $item.Port) {
        Write-Host "  ✔ $($item.Name) is REACHABLE on Port $($item.Port)" -ForegroundColor Green
    } else {
        Write-Host "  ✖ $($item.Name) NOT REACHABLE on Port $($item.Port)" -ForegroundColor Red
    }
}

# 2. Acquire JWT Token from Keycloak
Write-Host "`n[2/3] Acquiring OAuth2 JWT Token from Keycloak..." -ForegroundColor Yellow
$token = $null
try {
    $body = @{
        client_id  = "logiflow-client"
        grant_type = "password"
        username   = "admin"
        password   = "admin123"
    }
    $tokenRes = Invoke-RestMethod -Uri "http://localhost:8090/realms/logiflow/protocol/openid-connect/token" -Method Post -Body $body -TimeoutSec 5
    $token = $tokenRes.access_token
    Write-Host "  ✔ Successfully retrieved JWT Bearer Token (Expires in $($tokenRes.expires_in)s)" -ForegroundColor Green
} catch {
    Write-Host "  ✖ Failed to acquire Keycloak token: $($_.Exception.Message)" -ForegroundColor Red
}

# 3. Test All 10 Microservices
Write-Host "`n[3/3] Checking Microservice Status (Port & Endpoint)..." -ForegroundColor Yellow

$services = @(
    @{ Name = "api-gateway"; Port = 8080; Endpoint = "/" },
    @{ Name = "customer-service"; Port = 8081; Endpoint = "/api/customers" },
    @{ Name = "product-service"; Port = 8082; Endpoint = "/api/products" },
    @{ Name = "inventory-service"; Port = 8083; Endpoint = "/api/inventory" },
    @{ Name = "order-service"; Port = 8084; Endpoint = "/api/orders" },
    @{ Name = "fleet-service"; Port = 8085; Endpoint = "/api/fleet" },
    @{ Name = "delivery-service"; Port = 8086; Endpoint = "/api/deliveries" },
    @{ Name = "route-service"; Port = 8087; Endpoint = "/api/routes" },
    @{ Name = "tracking-service"; Port = 8088; Endpoint = "/api/tracking" },
    @{ Name = "notification-service"; Port = 8089; Endpoint = "/api/notifications" }
)

$results = @()

foreach ($s in $services) {
    $isPortOpen = Test-PortFast "127.0.0.1" $s.Port
    $statusText = "OFFLINE"
    $latency = "-"
    
    if ($isPortOpen) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        try {
            $headers = @{}
            if ($token) {
                $headers["Authorization"] = "Bearer $token"
            }
            $resp = Invoke-WebRequest -Uri "http://localhost:$($s.Port)$($s.Endpoint)" -Method Get -Headers $headers -TimeoutSec 3 -UseBasicParsing
            $sw.Stop()
            $statusText = "RUNNING (HTTP $($resp.StatusCode))"
            $latency = "$($sw.ElapsedMilliseconds) ms"
        } catch {
            $sw.Stop()
            if ($_.Exception.Response) {
                $code = $_.Exception.Response.StatusCode.value__
                $statusText = "RUNNING (HTTP $code)"
                $latency = "$($sw.ElapsedMilliseconds) ms"
            } else {
                $statusText = "PORT OPEN (No HTTP)"
            }
        }
    }

    $results += [PSCustomObject]@{
        Service      = $s.Name
        Port         = $s.Port
        Status       = $statusText
        ResponseTime = $latency
        TestEndpoint = $s.Endpoint
    }
}

Write-Host ""
$results | Format-Table -AutoSize

# 4. Gateway Route Verification (if Gateway is UP)
$gw = $results | Where-Object { $_.Service -eq "api-gateway" -and $_.Status -like "*RUNNING*" }
if ($gw -and $token) {
    Write-Host "`n[BONUS] Verifying End-to-End Route via Gateway (8080 -> 8082)..." -ForegroundColor Yellow
    try {
        $gwHeaders = @{ Authorization = "Bearer $token" }
        $gwResp = Invoke-RestMethod -Uri "http://localhost:8080/api/products" -Method Get -Headers $gwHeaders -TimeoutSec 5
        Write-Host "  ✔ Gateway Route '/api/products' verified successfully! Status: 200 OK" -ForegroundColor Green
    } catch {
        Write-Host "  ✖ Gateway Route test failed: $_" -ForegroundColor Red
    }
}

Write-Host "`n=====================================================================" -ForegroundColor Cyan
Write-Host "                           Test Run Complete                         " -ForegroundColor Cyan
Write-Host "=====================================================================" -ForegroundColor Cyan

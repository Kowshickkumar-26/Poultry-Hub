# Starts all 3 PoultryHub microservices and the React frontend locally
# Usage:
#   .\start-local.ps1            (skips services already running)
#   .\start-local.ps1 -Restart   (safely stops existing PoultryHub instances first, then starts fresh)
param(
  [switch]$Restart
)

$root = $PSScriptRoot

if ($Restart) {
  Write-Host "Restarting PoultryHub services..." -ForegroundColor Cyan
  & "$root\stop-local.ps1"
}

function Start-IfPortFree {
  param(
    [string]$Name,
    [int]$Port,
    [string]$Command
  )
  $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($listener) {
    $proc = Get-CimInstance Win32_Process -Filter "ProcessId=$($listener.OwningProcess)" -ErrorAction SilentlyContinue
    Write-Host "[SKIP] $Name port $Port is already in use by PID $($listener.OwningProcess) ($($proc.Name))." -ForegroundColor Yellow
    return
  }
  Start-Process powershell -ArgumentList '-NoExit','-Command',"`$Host.UI.RawUI.WindowTitle='$Name ($Port)'; $Command"
  Write-Host "[START] $Name on port $Port" -ForegroundColor Green
}

Start-IfPortFree -Name "auth-service"       -Port 8081 -Command "Set-Location '$root\auth-service'; .\mvnw.cmd -o spring-boot:run"
Start-IfPortFree -Name "operations-service" -Port 8082 -Command "Set-Location '$root\operations-service'; .\mvnw.cmd -o spring-boot:run"
Start-IfPortFree -Name "ai-service"         -Port 8083 -Command "Set-Location '$root\ai-service'; .\mvnw.cmd -o spring-boot:run"
Start-IfPortFree -Name "frontend"           -Port 5173 -Command "Set-Location '$root\frontend'; npm run dev"

Write-Host ""
Write-Host "Endpoints:" -ForegroundColor Cyan
Write-Host "  auth-service:       http://localhost:8081/api/health"
Write-Host "  operations-service: http://localhost:8082/api/health"
Write-Host "  ai-service:         http://localhost:8083/api/health"
Write-Host "  frontend:           http://localhost:5173"

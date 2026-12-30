# Safely stops ONLY PoultryHub microservice and Vite frontend processes (never touches unrelated apps)
$stopped = 0

# 1. Stop PoultryHub Java services by exact main class name
$poultryJava = Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue |
  Where-Object {
    $_.CommandLine -match 'com\.poultry\.(auth\.AuthServiceApplication|operations\.OperationsServiceApplication|ai\.AiServiceApplication)'
  }

foreach ($proc in $poultryJava) {
  Stop-Process -Id $proc.ProcessId -Force -ErrorAction SilentlyContinue
  Write-Host "[STOPPED] Java PID $($proc.ProcessId)" -ForegroundColor Green
  $stopped++
}

# 2. Stop PoultryHub Vite frontend dev server (only if running from this repo path)
$rootEscaped = [regex]::Escape($PSScriptRoot)
$poultryNode = Get-CimInstance Win32_Process -Filter "Name='node.exe'" -ErrorAction SilentlyContinue |
  Where-Object { $_.CommandLine -match $rootEscaped -and $_.CommandLine -match 'vite' }

foreach ($proc in $poultryNode) {
  Stop-Process -Id $proc.ProcessId -Force -ErrorAction SilentlyContinue
  Write-Host "[STOPPED] Frontend Vite PID $($proc.ProcessId)" -ForegroundColor Green
  $stopped++
}

if ($stopped -eq 0) {
  Write-Host "No running PoultryHub processes found." -ForegroundColor Yellow
} else {
  Start-Sleep -Seconds 2
  Write-Host "Stopped $stopped PoultryHub process(es)." -ForegroundColor Cyan
}

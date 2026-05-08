@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0.."

echo ========================================
echo IoT Device Platform - Start All
echo ========================================

docker compose version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Docker Compose is not available.
  pause
  exit /b 1
)

echo [0/4] Ensure EMQX mTLS certificates...
call scripts\ensure-emqx-certs.cmd
if errorlevel 1 (
  echo [ERROR] EMQX certificate initialization failed.
  pause
  exit /b 1
)

echo [1/4] Stop old containers...
docker compose down

echo [2/4] Build and start services...
docker compose up -d --build
if errorlevel 1 (
  echo [ERROR] docker compose up failed.
  pause
  exit /b 1
)

echo [3/4] Waiting backend health...
set RETRY=0
:WAIT_BACKEND
set /a RETRY+=1
curl -s http://localhost:8080/actuator/health >nul 2>nul
if errorlevel 1 (
  if !RETRY! GEQ 60 (
    echo [ERROR] Backend is not ready. Showing logs...
    docker compose logs --tail=120 backend
    pause
    exit /b 1
  )
  timeout /t 3 /nobreak >nul
  goto WAIT_BACKEND
)

echo [4/4] Seed demo data...
curl -s -X POST http://localhost:8080/api/mock/seed >nul 2>nul

echo.
echo ========================================
echo Started successfully
echo Frontend:          http://localhost
echo Backend Health:    http://localhost:8080/actuator/health
echo Prometheus Metrics:http://localhost:8080/actuator/prometheus
echo EMQX Dashboard:    http://localhost:18083  admin/public123
echo MySQL:             localhost:3306 root/root123456 database=iot_platform
echo ========================================
echo.
pause

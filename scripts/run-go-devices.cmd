@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\device-simulator-go"

echo ========================================
echo Start Go Batch Device Simulator
echo ========================================

go version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Go not found. Please install Go 1.22+.
  pause
  exit /b 1
)
go version

echo [1/2] Downloading Go dependencies...
go mod tidy
if errorlevel 1 (
  echo [ERROR] go mod tidy failed.
  pause
  exit /b 1
)

echo [2/2] Starting Go devices...
go run . --config config.yaml --count 100
pause

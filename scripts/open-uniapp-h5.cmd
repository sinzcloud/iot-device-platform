@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
cd /d "%~dp0.."

echo ========================================
echo Open uni-app H5
echo ========================================

echo [1/4] Checking Node.js...
node -v
if errorlevel 1 (
  echo [ERROR] Node.js not found. Please install Node.js 18+.
  pause
  exit /b 1
)

echo [2/4] Checking pnpm...
where pnpm.cmd >nul 2>nul
if errorlevel 1 (
  echo [WARN] pnpm not found, installing pnpm globally...
  call npm install -g pnpm
  if errorlevel 1 (
    echo [ERROR] Failed to install pnpm.
    pause
    exit /b 1
  )
)

cd uniapp-iot-app

echo [3/4] Installing uni-app dependencies...
if exist node_modules (
  echo [INFO] node_modules exists, running pnpm install...
) else (
  echo [INFO] node_modules not found, fresh install...
)
call pnpm.cmd install
if errorlevel 1 (
  echo [WARN] pnpm install failed. Cleaning node_modules and retrying...
  if exist node_modules rmdir /s /q node_modules
  if exist pnpm-lock.yaml del /f /q pnpm-lock.yaml
  call pnpm.cmd install
  if errorlevel 1 (
    echo [ERROR] pnpm install failed again.
    pause
    exit /b 1
  )
)

echo [4/4] Starting uni-app H5 on http://localhost:5174 ...
start "uni-app H5" cmd /k "cd /d %cd% && call pnpm.cmd dev:h5 -- --host 0.0.0.0 --port 5174"

timeout /t 3 >nul
start http://localhost:5174
pause

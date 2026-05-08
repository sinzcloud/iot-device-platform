@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0..\factory-tool-desktop"

set COREPACK_ENABLE_DOWNLOAD_PROMPT=0
set npm_config_registry=https://registry.npmmirror.com
set ELECTRON_MIRROR=https://npmmirror.com/mirrors/electron/
set ELECTRON_BUILDER_BINARIES_MIRROR=https://npmmirror.com/mirrors/electron-builder-binaries/

echo ========================================
echo Build Factory Tool Windows EXE
echo ========================================

echo [1/5] Checking Node.js...
where node >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Node.js not found. Please install Node.js 18+.
  pause
  exit /b 1
)
node -v

echo [2/5] Checking pnpm...
where pnpm.cmd >nul 2>nul
if errorlevel 1 (
  echo [INFO] pnpm not found. Trying Corepack...
  where corepack >nul 2>nul
  if not errorlevel 1 (
    call corepack enable
    call corepack prepare pnpm@9.12.3 --activate
  )
)
where pnpm.cmd >nul 2>nul
if errorlevel 1 (
  echo [INFO] Corepack pnpm is not available. Installing pnpm globally by npm...
  call npm.cmd install -g pnpm@9.12.3 --registry=https://registry.npmmirror.com
)
where pnpm.cmd >nul 2>nul
if errorlevel 1 (
  echo [ERROR] pnpm still not found. Please run manually: npm install -g pnpm
  pause
  exit /b 1
)
call pnpm.cmd -v
if errorlevel 1 (
  echo [ERROR] pnpm exists but cannot run.
  pause
  exit /b 1
)

echo [3/5] Cleaning old release...
if exist release rmdir /s /q release
if exist dist rmdir /s /q dist

echo [4/5] Installing dependencies...
echo [INFO] This may take several minutes on first run, especially Electron download.
call pnpm.cmd install --registry=https://registry.npmmirror.com
if errorlevel 1 (
  echo [ERROR] pnpm install failed.
  pause
  exit /b 1
)

echo [5/5] Building Windows EXE...
echo [INFO] Building unpacked EXE first. Output: release\win-unpacked\Factory Tool.exe
call pnpm.cmd pack:win
if errorlevel 1 (
  echo [ERROR] EXE build failed.
  pause
  exit /b 1
)

if exist "release\win-unpacked\Factory Tool.exe" (
  echo.
  echo [OK] Factory Tool EXE generated:
  echo %cd%\release\win-unpacked\Factory Tool.exe
  echo.
) else (
  echo [ERROR] Build finished but EXE was not found.
  echo Please check factory-tool-desktop\release output.
  pause
  exit /b 1
)

pause

@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0.."

set EXE=factory-tool-desktop\release\win-unpacked\Factory Tool.exe

if exist "%EXE%" (
  echo [OK] Starting Factory Tool EXE...
  start "" "%EXE%"
  exit /b 0
)

echo [INFO] Factory Tool EXE not found.
echo [INFO] Building Windows EXE first...
call scripts\build-factory-exe.cmd
if errorlevel 1 (
  echo [ERROR] Failed to build Factory Tool EXE.
  pause
  exit /b 1
)

if exist "%EXE%" (
  echo [OK] Starting Factory Tool EXE...
  start "" "%EXE%"
  exit /b 0
)

echo [ERROR] EXE still not found after build: %EXE%
echo Please check factory-tool-desktop\release output.
pause
exit /b 1

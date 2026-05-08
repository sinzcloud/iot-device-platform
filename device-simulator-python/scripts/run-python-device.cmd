@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0\.."
echo ========================================
echo Python IoT Device Simulator
echo ========================================
py -3 --version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Python 3 not found. Please install Python 3 and use py -3.
  pause
  exit /b 1
)
echo [1/3] Installing dependencies...
py -3 -m pip install --upgrade pip --proxy=""
py -3 -m pip install -r requirements.txt --proxy=""
if errorlevel 1 (
  echo [WARN] Install failed, try installing PySocks for SOCKS proxy support...
  py -3 -m pip install pysocks --proxy=""
  py -3 -m pip install -r requirements.txt --proxy=""
)
if errorlevel 1 (
  echo [ERROR] Failed to install Python dependencies.
  pause
  exit /b 1
)
echo [2/3] Starting simulator...
if "%~1"=="" (
  set CONFIG=config\device-SN-WEB-0001.json
) else (
  set CONFIG=%~1
)
echo [3/3] Config: !CONFIG!
py -3 simulator.py --config "!CONFIG!"
pause

@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0\.."
echo ========================================
echo Python IoT Device Simulator mTLS Mode
echo ========================================
py -3 -m pip install -r requirements.txt --proxy=""
if "%~1"=="" (
  set CONFIG=config\device-SN-WEB-0001.json
) else (
  set CONFIG=%~1
)
py -3 simulator.py --config "!CONFIG!" --tls --port 8883
pause

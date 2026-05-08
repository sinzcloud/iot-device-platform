@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0\.."
set COUNT=%~1
if "%COUNT%"=="" set COUNT=10
py -3 -m pip install -r requirements.txt --proxy=""
py -3 multi_devices.py --count %COUNT%
pause

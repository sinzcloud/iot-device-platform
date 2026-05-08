@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0\.."

echo ========================================
echo Python IoT Device Simulator - BLE Provision Mode
echo ========================================

set DEVICE_SN=%~1
if "%DEVICE_SN%"=="" set DEVICE_SN=SN-WEB-0001
set BLE_PORT=%~2
if "%BLE_PORT%"=="" set BLE_PORT=19090
set CONFIG_FILE=config\device-%DEVICE_SN%.json
if not exist "%CONFIG_FILE%" (
  echo [WARN] Config file %CONFIG_FILE% not found.
  echo [INFO] Falling back to config\device-SN-WEB-0001.json
  set CONFIG_FILE=config\device-SN-WEB-0001.json
)

py -3 --version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Python 3 not found. Please install Python 3 and ensure py launcher is available.
  pause
  exit /b 1
)

set HTTP_PROXY=
set HTTPS_PROXY=
set ALL_PROXY=
set http_proxy=
set https_proxy=
set all_proxy=
set NO_PROXY=localhost,127.0.0.1
set no_proxy=localhost,127.0.0.1

py -3 -m ensurepip --upgrade >nul 2>nul
py -3 -m pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple --proxy ""
if errorlevel 1 (
  echo [ERROR] Failed to install Python dependencies.
  pause
  exit /b 1
)

echo.
echo [INFO] Device starts OFFLINE and waits for simulated BLE provisioning.
echo [INFO] Open uni-app H5, add device, enter Wi-Fi, then click BLE provisioning.
echo [INFO] BLE local endpoint: http://127.0.0.1:%BLE_PORT%/ble/provision
echo.
py -3 simulator.py --config "%CONFIG_FILE%" --device "%DEVICE_SN%" --wait-provision --ble-port %BLE_PORT%
pause

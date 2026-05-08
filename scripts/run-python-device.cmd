@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0.."

set DEVICE_SN=%1
if "%DEVICE_SN%"=="" set DEVICE_SN=SN-WEB-0001

set CONFIG_FILE=config\device-%DEVICE_SN%.json
if not exist "device-simulator-python\%CONFIG_FILE%" (
  echo [WARN] Config file device-simulator-python\%CONFIG_FILE% not found.
  echo [INFO] Falling back to config\device-SN-WEB-0001.json
  set CONFIG_FILE=config\device-SN-WEB-0001.json
)

echo ========================================
echo Start Python Real Device Simulator
echo ========================================
echo Device: %DEVICE_SN%
echo Config: device-simulator-python\%CONFIG_FILE%
echo.

echo [1/6] Checking backend health...
curl -s http://localhost:8080/actuator/health >nul 2>nul
if errorlevel 1 (
  echo [WARN] Backend is not ready at http://localhost:8080.
  echo Please run scripts\start-all.cmd first.
)

echo [2/6] Ensuring EMQX certificates...
call scripts\ensure-emqx-certs.cmd
if errorlevel 1 (
  echo [ERROR] EMQX certificates are not ready.
  pause
  exit /b 1
)

if not exist certs\client.crt (
  echo [3/6] Client certificate is missing. Generating default client certificate...
  call scripts\generate-client-cert.cmd %DEVICE_SN%
  if errorlevel 1 (
    echo [ERROR] Failed to generate client certificate.
    pause
    exit /b 1
  )
) else (
  echo [3/6] Client certificate exists.
)

echo [4/6] Checking Python 3...
py -3 --version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Python 3 not found. Please install Python 3 and ensure py launcher is available.
  pause
  exit /b 1
)
py -3 --version

cd /d "%~dp0..\device-simulator-python"

if not exist certs mkdir certs
copy /Y ..\certs\ca.crt certs\cacert.pem >nul 2>nul
copy /Y ..\certs\client.crt certs\device.crt >nul 2>nul
copy /Y ..\certs\client.key certs\device.key >nul 2>nul

echo [5/6] Installing Python dependencies...
REM Avoid pip SOCKS proxy error when Windows system/v2ray/clash proxy is enabled but PySocks is not installed.
set HTTP_PROXY=
set HTTPS_PROXY=
set ALL_PROXY=
set http_proxy=
set https_proxy=
set all_proxy=
set NO_PROXY=localhost,127.0.0.1
set no_proxy=localhost,127.0.0.1

py -3 -m ensurepip --upgrade >nul 2>nul
py -3 -m pip install --upgrade pip -i https://pypi.tuna.tsinghua.edu.cn/simple --proxy ""
py -3 -m pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple --proxy ""
if errorlevel 1 (
  echo [ERROR] Failed to install Python dependencies.
  echo [TIP] If you use v2rayN/Clash, disable system proxy or run: py -3 -m pip install PySocks
  pause
  exit /b 1
)

echo [6/6] Starting simulator...
py -3 simulator.py --config "%CONFIG_FILE%"
pause

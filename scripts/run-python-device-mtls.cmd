@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0.."

set DEVICE_SN=%1
if "%DEVICE_SN%"=="" set DEVICE_SN=SN-WEB-0001
set CONFIG_FILE=config\device-%DEVICE_SN%.json
if not exist "device-simulator-python\%CONFIG_FILE%" set CONFIG_FILE=config\device-SN-WEB-0001.json

call scripts\ensure-emqx-certs.cmd
if errorlevel 1 exit /b 1
call scripts\generate-client-cert.cmd %DEVICE_SN%
if errorlevel 1 exit /b 1

cd /d "%~dp0..\device-simulator-python"
if not exist certs mkdir certs
copy /Y ..\certs\ca.crt certs\cacert.pem >nul 2>nul
copy /Y ..\certs\client.crt certs\device.crt >nul 2>nul
copy /Y ..\certs\client.key certs\device.key >nul 2>nul

set HTTP_PROXY=
set HTTPS_PROXY=
set ALL_PROXY=
set http_proxy=
set https_proxy=
set all_proxy=
set NO_PROXY=localhost,127.0.0.1
set no_proxy=localhost,127.0.0.1

py -3 -m pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple --proxy ""
if errorlevel 1 pause & exit /b 1
py -3 simulator.py --config "%CONFIG_FILE%" --tls
pause

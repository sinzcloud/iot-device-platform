@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0.."

if "%1"=="" (
  set DEVICE_SN=SN-WEB-0001
) else (
  set DEVICE_SN=%1
)

call scripts\ensure-emqx-certs.cmd
if errorlevel 1 (
  echo [ERROR] CA certificate is not ready.
  pause
  exit /b 1
)

if not exist certs mkdir certs
copy /Y docker\emqx\certs\cacert.pem certs\ca.crt >nul

openssl version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] OpenSSL not found. Cannot generate client certificate.
  pause
  exit /b 1
)

openssl genrsa -out certs\client.key 2048
if errorlevel 1 exit /b 1
openssl req -new -key certs\client.key -subj "/CN=%DEVICE_SN%/O=Sinz IoT Device" -out certs\client.csr
if errorlevel 1 exit /b 1
openssl x509 -req -in certs\client.csr -CA docker\emqx\certs\cacert.pem -CAkey docker\emqx\certs\ca.key -CAcreateserial -out certs\client.crt -days 3650 -sha256
if errorlevel 1 exit /b 1

echo.
echo [OK] Client certificate generated.
echo DEVICE_SN=%DEVICE_SN%
echo ca:   certs\ca.crt
echo cert: certs\client.crt
echo key:  certs\client.key
echo.
pause

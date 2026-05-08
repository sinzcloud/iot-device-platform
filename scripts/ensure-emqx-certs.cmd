@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0.."

if not exist docker\emqx\certs mkdir docker\emqx\certs

if exist docker\emqx\certs\key.pem if exist docker\emqx\certs\cert.pem if exist docker\emqx\certs\cacert.pem if exist docker\emqx\certs\ca.key (
  echo [OK] EMQX mTLS certificates exist.
  exit /b 0
)

echo [INFO] EMQX mTLS certificates are missing. Generating now...
openssl version >nul 2>nul
if errorlevel 1 (
  echo [ERROR] OpenSSL not found.
  echo Install OpenSSL for Windows or Git for Windows, then retry.
  echo Required files: docker\emqx\certs\key.pem cert.pem cacert.pem ca.key
  exit /b 1
)

del /Q docker\emqx\certs\key.pem docker\emqx\certs\cert.pem docker\emqx\certs\cacert.pem docker\emqx\certs\ca.key docker\emqx\certs\server.csr docker\emqx\certs\ca.srl 2>nul

openssl genrsa -out docker\emqx\certs\ca.key 2048
if errorlevel 1 exit /b 1
openssl req -x509 -new -nodes -key docker\emqx\certs\ca.key -sha256 -days 3650 -out docker\emqx\certs\cacert.pem -subj "/CN=Sinz-IoT-Root-CA"
if errorlevel 1 exit /b 1
openssl genrsa -out docker\emqx\certs\key.pem 2048
if errorlevel 1 exit /b 1
openssl req -new -key docker\emqx\certs\key.pem -out docker\emqx\certs\server.csr -subj "/CN=localhost"
if errorlevel 1 exit /b 1
openssl x509 -req -in docker\emqx\certs\server.csr -CA docker\emqx\certs\cacert.pem -CAkey docker\emqx\certs\ca.key -CAcreateserial -out docker\emqx\certs\cert.pem -days 3650 -sha256
if errorlevel 1 exit /b 1
copy /Y docker\emqx\certs\cacert.pem docker\emqx\certs\ca.crt >nul
copy /Y docker\emqx\certs\cert.pem docker\emqx\certs\server.crt >nul
copy /Y docker\emqx\certs\key.pem docker\emqx\certs\server.key >nul

echo [OK] EMQX mTLS certificates generated.
exit /b 0

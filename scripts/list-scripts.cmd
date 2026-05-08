@echo off
chcp 65001 >nul
cd /d "%~dp0.."

echo Active scripts:
echo   scripts\start-all.cmd              Start Docker services: backend/mysql/redis/emqx/frontend
echo   scripts\stop-all.cmd               Stop Docker services
echo   scripts\ensure-emqx-certs.cmd      Generate EMQX mTLS server certificates if missing
echo   scripts\generate-client-cert.cmd   Generate client certificate for real device simulator
echo   scripts\build-factory-exe.cmd      Build Windows EXE for factory tool
echo   scripts\open-factory-tool.cmd      Open Factory Tool EXE, build first if missing
echo   scripts\open-uniapp-h5.cmd         Start uni-app H5 app
echo   scripts\run-python-device.cmd      Start Python real device simulator with py -3
echo   scripts\run-python-device-mtls.cmd Start Python simulator with mTLS 8883
echo   scripts\run-python-device-ble.cmd  Start Python simulator in BLE provisioning mode
echo   scripts\run-go-devices.cmd         Start Go batch device simulator
echo   scripts\open-demo-portal.cmd       Open local documentation portal
echo.
echo Removed old scripts:
echo   open-app-simulator.cmd / open-web-simulator.cmd / open-factory-simulator.cmd / start-simulator.cmd / run-mtls-simulator.cmd
pause

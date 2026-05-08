@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\device-simulator-python"
call scripts\run-python-device-ble.cmd %1 %2

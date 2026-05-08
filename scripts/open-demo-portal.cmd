@echo off
chcp 65001 >nul
cd /d "%~dp0.."
start "" "%cd%\demo-portal\index.html"

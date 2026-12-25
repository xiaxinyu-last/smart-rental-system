@echo off
title 智慧租车系统一键停止
echo 正在停止智慧租车系统...
echo.

for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8081" ^| findstr "LISTENING"') do taskkill /f /pid %%p
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":5173" ^| findstr "LISTENING"') do taskkill /f /pid %%p

echo.
echo 已停止。如需重新启动，请双击 start.bat。
echo.
pause

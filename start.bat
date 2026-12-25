@echo off
title 智慧租车系统一键启动
cd /d %~dp0
set "MYSQL_HOME=E:\devtools\mysql-8.4.13.1-winx64"
set "REDIS_HOME=E:\devtools\redis"

echo ============================================
echo    智慧租车系统  一键启动
echo ============================================
echo.

echo [1/6] 检查 MySQL / Redis 环境...
netstat -ano | findstr ":3306" | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    echo   MySQL 未运行，正在启动...
    start "rental-mysql" /min "%MYSQL_HOME%\bin\mysqld.exe" --defaults-file="%MYSQL_HOME%\my.ini"
) else (
    echo   MySQL 已运行
)
netstat -ano | findstr ":6379" | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    echo   Redis 未运行，正在启动...
    start "rental-redis" /min "%REDIS_HOME%\redis-server.exe" --port 6379 --bind 127.0.0.1 --dir "%REDIS_HOME%\data"
) else (
    echo   Redis 已运行
)

echo [2/6] 等待 MySQL 和 Redis 就绪...
set wait=0
:wait_infra
netstat -ano | findstr ":3306" | findstr "LISTENING" >nul 2>&1
if errorlevel 1 goto infra_next
netstat -ano | findstr ":6379" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 goto infra_ok
:infra_next
set /a wait+=1
if %wait% GEQ 30 goto infra_fail
ping -n 2 127.0.0.1 >nul
goto wait_infra

:infra_ok
echo   MySQL 与 Redis 已就绪
goto backend

:infra_fail
echo   [警告] MySQL 或 Redis 30 秒未就绪，请检查 E:\devtools 下的相关日志。

:backend
echo [3/6] 启动后端服务...
netstat -ano | findstr ":8081" | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    cd /d %~dp0backend
    start "rental-backend" cmd /c "java -jar target\rental-backend-1.0.0.jar > backend.log 2>&1"
    cd /d %~dp0
    echo   后端正在启动，约需 20 秒...
) else (
    echo   后端已在运行，跳过
)

echo [4/6] 启动前端服务...
netstat -ano | findstr ":5173" | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    cd /d %~dp0frontend
    start "rental-frontend" cmd /c "npm run dev > frontend.log 2>&1"
    cd /d %~dp0
    echo   前端正在启动...
) else (
    echo   前端已在运行，跳过
)

echo [5/6] 等待后端就绪...
set wait=0
:wait_backend
netstat -ano | findstr ":8081" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 goto backend_ok
set /a wait+=1
if %wait% GEQ 60 goto backend_fail
ping -n 2 127.0.0.1 >nul
goto wait_backend

:backend_ok
echo   后端已就绪，耗时约 %wait% 秒
goto open

:backend_fail
echo   [警告] 后端 60 秒未启动成功！
echo   请查看 backend 目录下的 backend.log 文件了解错误原因。
echo   常见原因：8081 端口被占用 / MySQL 未启动 / Java 未安装。

:open
echo [6/6] 打开浏览器...
start http://localhost:5173
echo.
echo 启动完成！
echo   后端日志：backend\backend.log
echo   前端日志：frontend\frontend.log
echo   停止系统：双击 stop.bat
echo.
echo 请勿关闭 rental-backend 和 rental-frontend 两个窗口。
echo.
pause
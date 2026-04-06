@echo off
chcp 65001 >nul
echo ==========================================
echo LoopFlow Workflow Services Startup
echo ==========================================
echo.

REM 检查Java环境
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Java is not installed or not in PATH
    pause
    exit /b 1
)

REM 检查Maven环境
mvn -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Maven is not installed or not in PATH
    pause
    exit /b 1
)

echo [INFO] Starting LoopFlow Workflow Services...
echo.

REM 启动工作流服务 (8082)
echo [INFO] Starting Workflow Service on port 8082...
cd loopflow-workflow
start "LoopFlow Workflow (8082)" cmd /k "mvn spring-boot:run"
cd ..
timeout /t 5 /nobreak >nul

REM 启动业务数据服务 (8083)
echo [INFO] Starting Business Data Service on port 8083...
cd loopflow-business-data
start "LoopFlow Business Data (8083)" cmd /k "mvn spring-boot:run"
cd ..
timeout /t 5 /nobreak >nul

echo.
echo [SUCCESS] Services are starting...
echo.
echo Service URLs:
echo - Workflow Service: http://localhost:8082
echo - Business Data Service: http://localhost:8083
echo.
echo Please wait for services to fully start (check console windows for startup completion)
echo.
pause

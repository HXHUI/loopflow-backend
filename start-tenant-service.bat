@echo off
chcp 65001 >nul
echo ==========================================
echo LoopFlow Tenant Management Service
echo ==========================================
echo.

echo [INFO] Starting tenant management service...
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

REM 检查MySQL连接
echo [INFO] Checking MySQL connection...
mysql -u root -proot -e "SELECT 1;" >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Cannot connect to MySQL database
    echo Please make sure MySQL is running and credentials are correct
    pause
    exit /b 1
)

REM 初始化数据库
echo [INFO] Initializing platform metadata database...
mysql -u root -proot < sql\init-platform-metadata-unified.sql
if %errorlevel% neq 0 (
    echo [ERROR] Database initialization failed
    pause
    exit /b 1
)

echo [INFO] Database initialized successfully
echo.

REM 启动服务
echo [INFO] Starting tenant management service on port 8084...
cd loopflow-tenant
mvn spring-boot:run -Dspring-boot.run.profiles=local
if %errorlevel% neq 0 (
    echo [ERROR] Failed to start tenant management service
    pause
    exit /b 1
)

echo.
echo [SUCCESS] Tenant management service started successfully!
echo.
echo Service URLs:
echo - Tenant Management API: http://localhost:8084/api/v1/tenant
echo - Health Check: http://localhost:8084/api/v1/tenant/health
echo.
echo Available endpoints:
echo - POST /api/v1/tenant/register - Register new tenant
echo - GET  /api/v1/tenant/{tenantCode} - Get tenant info
echo - PUT  /api/v1/tenant/{tenantCode} - Update tenant
echo - DELETE /api/v1/tenant/{tenantCode} - Delete tenant
echo - POST /api/v1/tenant/{tenantCode}/activate - Activate tenant
echo - POST /api/v1/tenant/{tenantCode}/suspend - Suspend tenant
echo - GET  /api/v1/tenant/{tenantCode}/status - Get tenant status
echo - GET  /api/v1/tenant/{tenantCode}/config - Get tenant config
echo - PUT  /api/v1/tenant/{tenantCode}/config - Update tenant config
echo - POST /api/v1/tenant/{tenantCode}/config/reset - Reset tenant config
echo - GET  /api/v1/tenant/{tenantCode}/schema/exists - Check schema exists
echo.
pause

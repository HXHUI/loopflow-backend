@echo off
chcp 65001 >nul
echo ==========================================
echo LoopFlow Platform Database Initialization
echo ==========================================
echo.

echo [INFO] Initializing LoopFlow Platform databases...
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

REM 检查PostgreSQL连接
echo [INFO] Checking PostgreSQL connection...
psql -U loopflow -d postgres -c "SELECT 1;" >nul 2>&1
if %errorlevel% neq 0 (
    echo [WARNING] Cannot connect to PostgreSQL database
    echo PostgreSQL initialization will be skipped
    set SKIP_POSTGRES=true
) else (
    set SKIP_POSTGRES=false
)

echo.
echo [INFO] Starting database initialization...
echo.

REM 初始化平台元数据库 (MySQL)
echo [INFO] Initializing platform metadata database (MySQL)...
mysql -u root -proot < sql\init-platform-metadata-unified.sql
if %errorlevel% neq 0 (
    echo [ERROR] Platform metadata database initialization failed
    pause
    exit /b 1
)
echo [SUCCESS] Platform metadata database initialized successfully

REM 初始化租户业务数据库 (PostgreSQL)
if "%SKIP_POSTGRES%"=="false" (
    echo [INFO] Initializing tenant business database (PostgreSQL)...
    psql -U loopflow -d postgres -f sql\init-tenant-business-unified.sql
    if %errorlevel% neq 0 (
        echo [ERROR] Tenant business database initialization failed
        pause
        exit /b 1
    )
    echo [SUCCESS] Tenant business database initialized successfully
) else (
    echo [SKIP] PostgreSQL initialization skipped
)

echo.
echo [INFO] Starting services...
echo.

REM 启动API网关
echo [INFO] Starting API Gateway on port 8080...
cd loopflow-gateway
start "API Gateway" cmd /k "mvn spring-boot:run"
cd ..

REM 启动元数据服务
echo [INFO] Starting Metadata Service on port 8081...
cd loopflow-metadata
start "Metadata Service" cmd /k "mvn spring-boot:run -Dspring-boot.run.profiles=postgresql"
cd ..

REM 启动租户管理服务
echo [INFO] Starting Tenant Management Service on port 8083...
cd loopflow-tenant
start "Tenant Service" cmd /k "mvn spring-boot:run"
cd ..

REM 等待服务启动
echo [INFO] Waiting for services to start...
timeout /t 30 /nobreak >nul

echo.
echo [SUCCESS] LoopFlow Platform started successfully!
echo.
echo Service URLs:
echo - API Gateway: http://localhost:8080
echo - Metadata Service: http://localhost:8081
echo - Tenant Management: http://localhost:8083
echo.
echo Database Information:
echo - Platform Metadata (MySQL): localhost:3306/platform_metadata
echo - Tenant Business (PostgreSQL): localhost:5432/tenant_business
echo.
echo Available APIs:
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
echo Test Commands:
echo - Test tenant registration:
echo   curl -X POST http://localhost:8083/api/v1/tenant/register ^
echo        -H "Content-Type: application/json" ^
echo        -d "{\"tenantName\":\"Test Company\",\"tenantCode\":\"test_company\",\"industryTemplate\":\"general\"}"
echo.
echo - Test tenant info:
echo   curl http://localhost:8083/api/v1/tenant/test_tenant_a
echo.
pause

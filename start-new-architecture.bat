@echo off
chcp 65001 >nul
echo ========================================
echo LoopFlow 新架构初始化脚本
echo ========================================
echo.

echo [1/3] 初始化平台元数据库...
echo 执行: init-platform-metadata.sql
mysql -u root -proot -e "source sql/init-platform-metadata.sql"
if %errorlevel% neq 0 (
    echo 平台元数据库初始化失败！
    pause
    exit /b 1
)
echo 平台元数据库初始化成功！
echo.

echo [2/3] 初始化租户业务数据库...
echo 执行: init-tenant-business-postgres.sql
psql -h localhost -p 5432 -U loopflow -d tenant_business -f sql/init-tenant-business-postgres.sql
if %errorlevel% neq 0 (
    echo 租户业务数据库初始化失败！
    pause
    exit /b 1
)
echo 租户业务数据库初始化成功！
echo.

echo [3/3] 启动元数据服务...
cd loopflow-metadata
set JAVA_HOME=D:\Program Files\Java\jdk-17
mvn spring-boot:run -Dspring-boot.run.profiles=postgresql

pause

@echo off
chcp 65001 >nul
echo ========================================
echo PostgreSQL连接测试
echo ========================================
echo.

echo 正在测试PostgreSQL连接...
echo 主机: localhost
echo 端口: 5432
echo 数据库: tenant_business
echo 用户名: loopflow
echo 密码: loopflow123
echo 版本: PostgreSQL 12 (兼容版本)
echo.

docker exec loopflow-postgres psql -U loopflow -d tenant_business -c "SELECT '连接成功!' as status, current_user as user, current_database() as database, version() as version;"

if %errorlevel% equ 0 (
    echo.
    echo ✅ PostgreSQL连接测试成功！
    echo.
    echo 📋 Navicat连接配置:
    echo    连接名: loopflow_PostgreSQL
    echo    主机: localhost
    echo    端口: 5432
    echo    初始数据库: tenant_business
    echo    用户名: loopflow
    echo    密码: loopflow123
    echo.
    echo 💡 如果仍然连接失败，请检查:
    echo    1. 确保密码输入正确: loopflow123
    echo    2. 确保用户名是: loopflow (不是root)
    echo    3. 确保初始数据库是: tenant_business
) else (
    echo.
    echo ❌ PostgreSQL连接测试失败！
)

echo.
pause
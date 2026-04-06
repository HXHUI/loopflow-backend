-- ========================================
-- LoopFlow 租户业务数据库初始化脚本 (PostgreSQL)
-- ========================================
-- 数据库：tenant_business
-- 用途：存储所有租户的业务数据
-- 架构：Schema级多租户隔离
-- ========================================

-- 连接到租户业务数据库
\c tenant_business;

-- ========================================
-- 租户Schema创建说明
-- ========================================
-- 注意：租户Schema的创建现在通过Java代码中的SchemaManagementService实现
-- 该服务会根据行业模板自动创建相应的表结构和初始化数据
-- 支持的行业模板：MANUFACTURING, RETAIL, FINANCE, HEALTHCARE, DEFAULT

-- ========================================
-- 创建Schema管理工具函数
-- ========================================

-- 检查Schema是否存在的函数
CREATE OR REPLACE FUNCTION schema_exists(schema_name VARCHAR)
RETURNS BOOLEAN AS $$
DECLARE
    exists_count INTEGER;
BEGIN
    SELECT COUNT(*) INTO exists_count
    FROM information_schema.schemata 
    WHERE schema_name = schema_exists.schema_name;
    
    RETURN exists_count > 0;
END;
$$ LANGUAGE plpgsql;

-- ========================================
-- 测试Schema创建说明
-- ========================================
-- 测试租户Schema现在通过Java代码自动创建
-- 当注册新租户时，系统会自动调用SchemaManagementService创建相应的Schema

-- ========================================
-- 显示创建结果
-- ========================================
SELECT 'Tenant business database (PostgreSQL) initialized successfully!' as message;
SELECT COUNT(*) as schema_count FROM information_schema.schemata WHERE schema_name LIKE 'tenant_%';
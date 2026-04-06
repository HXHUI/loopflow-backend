-- ========================================
-- LoopFlow Platform 数据库初始化脚本
-- 版本: 2.0.0
-- 日期: 2025-10-23
-- 描述: 统一的数据库初始化脚本，支持MySQL和PostgreSQL
-- ========================================

-- ========================================
-- 第一部分：平台元数据库 (MySQL)
-- 数据库: platform_metadata
-- 用途: 存储平台级元数据、租户信息、用户信息、对象定义等
-- ========================================

-- 创建平台元数据库
CREATE DATABASE IF NOT EXISTS platform_metadata 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE platform_metadata;

-- ========================================
-- 1. 租户表 (tenants)
-- ========================================
CREATE TABLE IF NOT EXISTS tenants (
    id VARCHAR(50) PRIMARY KEY COMMENT '租户ID',
    tenant_name VARCHAR(200) NOT NULL COMMENT '租户名称',
    tenant_code VARCHAR(100) NOT NULL UNIQUE COMMENT '租户代码',
    industry_template VARCHAR(50) DEFAULT 'general' COMMENT '行业模板',
    schema_name VARCHAR(100) NOT NULL COMMENT 'Schema名称',
    status VARCHAR(20) DEFAULT 'TRIAL' COMMENT '租户状态: TRIAL, ACTIVE, SUSPENDED',
    contact_person VARCHAR(100) COMMENT '联系人',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    contact_email VARCHAR(255) COMMENT '联系邮箱',
    address TEXT COMMENT '地址',
    description TEXT COMMENT '描述',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) DEFAULT 'system' COMMENT '创建人',
    updated_by VARCHAR(50) DEFAULT 'system' COMMENT '更新人',
    deleted TINYINT(1) DEFAULT 0 COMMENT '逻辑删除标记'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户表';

-- ========================================
-- 2. 租户配置表 (tenant_configs)
-- ========================================
CREATE TABLE IF NOT EXISTS tenant_configs (
    id VARCHAR(50) PRIMARY KEY COMMENT '配置ID',
    tenant_id VARCHAR(50) NOT NULL COMMENT '租户ID',
    config_key VARCHAR(100) NOT NULL COMMENT '配置键',
    config_value TEXT COMMENT '配置值',
    config_type VARCHAR(50) DEFAULT 'STRING' COMMENT '配置类型: STRING, INTEGER, BOOLEAN',
    description TEXT COMMENT '配置描述',
    enabled TINYINT(1) DEFAULT 1 COMMENT '是否启用',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) DEFAULT 'system' COMMENT '创建人',
    updated_by VARCHAR(50) DEFAULT 'system' COMMENT '更新人',
    UNIQUE KEY uk_tenant_config (tenant_id, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户配置表';

-- ========================================
-- 3. 平台用户表 (platform_users)
-- ========================================
CREATE TABLE IF NOT EXISTS platform_users (
    id VARCHAR(50) PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '手机号',
    real_name VARCHAR(100) COMMENT '真实姓名',
    avatar_url VARCHAR(255) COMMENT '头像URL',
    tenant_code VARCHAR(50) COMMENT '所属租户代码',
    user_type VARCHAR(20) DEFAULT 'USER' COMMENT '用户类型: TENANT_ADMIN, USER',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE, INACTIVE, LOCKED',
    last_login_time TIMESTAMP NULL COMMENT '最后登录时间',
    last_login_ip VARCHAR(50) COMMENT '最后登录IP',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人',
    deleted TINYINT(1) DEFAULT 0 COMMENT '是否删除: 0-否, 1-是'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台用户表';

-- ========================================
-- 4. 租户成员表 (tenant_members)
-- ========================================
CREATE TABLE IF NOT EXISTS tenant_members (
    id VARCHAR(50) PRIMARY KEY COMMENT '成员ID',
    tenant_code VARCHAR(50) NOT NULL COMMENT '租户代码',
    user_id VARCHAR(50) NOT NULL COMMENT '用户ID',
    user_type VARCHAR(20) DEFAULT 'USER' COMMENT '用户类型: ADMIN, USER',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE, INACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人',
    deleted TINYINT(1) DEFAULT 0 COMMENT '是否删除: 0-否, 1-是',
    UNIQUE KEY uk_tenant_user (tenant_code, user_id),
    INDEX idx_tenant_code (tenant_code),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户成员表';

-- ========================================
-- 5. 用户Token表 (user_tokens)
-- ========================================
CREATE TABLE IF NOT EXISTS user_tokens (
    id VARCHAR(50) PRIMARY KEY COMMENT 'Token ID',
    user_id VARCHAR(50) NOT NULL COMMENT '用户ID',
    token VARCHAR(255) NOT NULL UNIQUE COMMENT 'Token值',
    expires_at TIMESTAMP NOT NULL COMMENT '过期时间',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted TINYINT(1) DEFAULT 0 COMMENT '是否删除: 0-否, 1-是',
    INDEX idx_user_id (user_id),
    INDEX idx_token (token),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户Token表';

-- ========================================
-- 6. 行业模板表 (industry_templates)
-- ========================================
CREATE TABLE IF NOT EXISTS industry_templates (
    id VARCHAR(50) PRIMARY KEY COMMENT '模板ID',
    template_name VARCHAR(100) NOT NULL COMMENT '模板名称',
    template_code VARCHAR(50) NOT NULL UNIQUE COMMENT '模板代码',
    description TEXT COMMENT '模板描述',
    config_json JSON COMMENT '模板配置JSON',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='行业模板表';

-- ========================================
-- 6. 对象定义表 (object_definitions)
-- ========================================
CREATE TABLE IF NOT EXISTS object_definitions (
    id VARCHAR(50) PRIMARY KEY COMMENT '对象ID',
    object_name VARCHAR(100) NOT NULL COMMENT '对象名称',
    display_name VARCHAR(200) COMMENT '显示名称',
    description TEXT COMMENT '对象描述',
    tenant_id VARCHAR(50) COMMENT '租户ID（NULL表示平台级）',
    category VARCHAR(50) COMMENT '分类',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE, INACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对象定义表';

-- ========================================
-- 7. 属性定义表 (attribute_definitions)
-- ========================================
CREATE TABLE IF NOT EXISTS attribute_definitions (
    id VARCHAR(50) PRIMARY KEY COMMENT '属性ID',
    object_id VARCHAR(50) NOT NULL COMMENT '对象ID',
    attribute_name VARCHAR(100) NOT NULL COMMENT '属性名称',
    display_name VARCHAR(200) COMMENT '显示名称',
    data_type VARCHAR(50) NOT NULL COMMENT '数据类型',
    is_required TINYINT(1) DEFAULT 0 COMMENT '是否必填',
    is_unique TINYINT(1) DEFAULT 0 COMMENT '是否唯一',
    default_value TEXT COMMENT '默认值',
    validation_rules JSON COMMENT '验证规则JSON',
    display_order INT DEFAULT 0 COMMENT '显示顺序',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人',
    FOREIGN KEY (object_id) REFERENCES object_definitions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='属性定义表';

-- ========================================
-- 8. 表单定义表 (form_definitions)
-- ========================================
CREATE TABLE IF NOT EXISTS form_definitions (
    id VARCHAR(50) PRIMARY KEY COMMENT '表单ID',
    object_id VARCHAR(50) NOT NULL COMMENT '对象ID',
    form_name VARCHAR(100) NOT NULL COMMENT '表单名称',
    display_name VARCHAR(200) COMMENT '显示名称',
    form_type VARCHAR(50) DEFAULT 'CREATE' COMMENT '表单类型: CREATE, EDIT, VIEW',
    layout_config JSON COMMENT '布局配置JSON',
    tenant_id VARCHAR(50) COMMENT '租户ID（NULL表示平台级）',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE, INACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人',
    FOREIGN KEY (object_id) REFERENCES object_definitions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='表单定义表';

-- ========================================
-- 9. 表单字段配置表 (form_field_configs)
-- ========================================
CREATE TABLE IF NOT EXISTS form_field_configs (
    id VARCHAR(50) PRIMARY KEY COMMENT '配置ID',
    form_id VARCHAR(50) NOT NULL COMMENT '表单ID',
    attribute_id VARCHAR(50) NOT NULL COMMENT '属性ID',
    field_order INT DEFAULT 0 COMMENT '字段顺序',
    is_visible TINYINT(1) DEFAULT 1 COMMENT '是否可见',
    is_readonly TINYINT(1) DEFAULT 0 COMMENT '是否只读',
    ui_config JSON COMMENT 'UI配置JSON',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人',
    FOREIGN KEY (form_id) REFERENCES form_definitions(id) ON DELETE CASCADE,
    FOREIGN KEY (attribute_id) REFERENCES attribute_definitions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='表单字段配置表';

-- ========================================
-- 10. 动态数据表 (object_data)
-- ========================================
CREATE TABLE IF NOT EXISTS object_data (
    id VARCHAR(50) PRIMARY KEY COMMENT '数据ID',
    object_name VARCHAR(100) NOT NULL COMMENT '对象名称',
    tenant_id VARCHAR(50) NOT NULL COMMENT '租户ID',
    data_json JSON NOT NULL COMMENT '数据JSON',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by VARCHAR(50) COMMENT '创建人',
    updated_by VARCHAR(50) COMMENT '更新人'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='动态数据表';

-- ========================================
-- 创建索引
-- ========================================
CREATE INDEX idx_tenants_tenant_code ON tenants(tenant_code);
CREATE INDEX idx_tenants_status ON tenants(status);
CREATE INDEX idx_tenants_industry_template ON tenants(industry_template);
CREATE INDEX idx_tenant_configs_tenant_id ON tenant_configs(tenant_id);
CREATE INDEX idx_tenant_configs_config_key ON tenant_configs(config_key);
CREATE INDEX idx_platform_users_username ON platform_users(username);
CREATE INDEX idx_platform_users_email ON platform_users(email);
CREATE INDEX idx_tenant_members_user_id ON tenant_members(user_id);
CREATE INDEX idx_tenant_members_tenant_id ON tenant_members(tenant_id);
CREATE INDEX idx_object_definitions_tenant_id ON object_definitions(tenant_id);
CREATE INDEX idx_attribute_definitions_object_id ON attribute_definitions(object_id);
CREATE INDEX idx_form_definitions_object_id ON form_definitions(object_id);
CREATE INDEX idx_form_definitions_tenant_id ON form_definitions(tenant_id);
CREATE INDEX idx_object_data_object_name ON object_data(object_name);
CREATE INDEX idx_object_data_tenant_id ON object_data(tenant_id);

-- ========================================
-- 插入初始数据
-- ========================================

-- 插入行业模板数据
INSERT IGNORE INTO industry_templates (id, template_name, template_code, description, created_at, updated_at, created_by, updated_by) VALUES
('template_001', '通用模板', 'general', '适用于各种行业的通用模板', NOW(), NOW(), 'system', 'system'),
('template_002', '制造业', 'manufacturing', '适用于制造业的专用模板', NOW(), NOW(), 'system', 'system'),
('template_003', '零售业', 'retail', '适用于零售业的专用模板', NOW(), NOW(), 'system', 'system'),
('template_004', '服务业', 'service', '适用于服务业的专用模板', NOW(), NOW(), 'system', 'system'),
('template_005', '建筑业', 'construction', '适用于建筑业的专用模板', NOW(), NOW(), 'system', 'system'),
('template_006', '金融业', 'finance', '适用于金融业的专用模板', NOW(), NOW(), 'system', 'system'),
('template_007', '教育业', 'education', '适用于教育业的专用模板', NOW(), NOW(), 'system', 'system'),
('template_008', '医疗业', 'healthcare', '适用于医疗业的专用模板', NOW(), NOW(), 'system', 'system');

-- 插入测试租户数据
INSERT IGNORE INTO tenants (id, tenant_name, tenant_code, industry_template, schema_name, status, contact_person, contact_email, description, created_at, updated_at, created_by, updated_by) VALUES
('tenant_001', '测试租户A', 'test_tenant_a', 'general', 'tenant_test_tenant_a', 'ACTIVE', '张三', 'zhangsan@example.com', '测试租户A的描述', NOW(), NOW(), 'system', 'system'),
('tenant_002', '测试租户B', 'test_tenant_b', 'manufacturing', 'tenant_test_tenant_b', 'TRIAL', '李四', 'lisi@example.com', '测试租户B的描述', NOW(), NOW(), 'system', 'system'),
('tenant_003', '测试租户C', 'test_tenant_c', 'retail', 'tenant_test_tenant_c', 'SUSPENDED', '王五', 'wangwu@example.com', '测试租户C的描述', NOW(), NOW(), 'system', 'system');

-- 插入测试租户配置数据
INSERT IGNORE INTO tenant_configs (id, tenant_id, config_key, config_value, config_type, description, enabled, created_at, updated_at, created_by, updated_by) VALUES
('config_001', 'tenant_001', 'max_users', '50', 'INTEGER', '最大用户数', 1, NOW(), NOW(), 'system', 'system'),
('config_002', 'tenant_001', 'storage_limit', '100', 'INTEGER', '存储限制(GB)', 1, NOW(), NOW(), 'system', 'system'),
('config_003', 'tenant_001', 'api_rate_limit', '1000', 'INTEGER', 'API调用限制(次/小时)', 1, NOW(), NOW(), 'system', 'system'),
('config_004', 'tenant_001', 'enable_workflow', 'true', 'BOOLEAN', '启用工作流', 1, NOW(), NOW(), 'system', 'system'),
('config_005', 'tenant_001', 'enable_report', 'true', 'BOOLEAN', '启用报表', 1, NOW(), NOW(), 'system', 'system');

-- ========================================
-- 创建视图
-- ========================================

-- 租户概览视图
CREATE OR REPLACE VIEW tenant_overview AS
SELECT 
    t.id,
    t.tenant_name,
    t.tenant_code,
    t.industry_template,
    t.status,
    t.contact_person,
    t.contact_email,
    t.created_at,
    COUNT(tc.id) as config_count
FROM tenants t
LEFT JOIN tenant_configs tc ON t.id = tc.tenant_id AND tc.enabled = 1
WHERE t.deleted = 0
GROUP BY t.id, t.tenant_name, t.tenant_code, t.industry_template, t.status, t.contact_person, t.contact_email, t.created_at;

-- ========================================
-- 创建存储过程
-- ========================================

-- 创建租户Schema存储过程
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS CreateTenantSchema(IN tenant_code VARCHAR(100))
BEGIN
    DECLARE schema_name VARCHAR(150);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    
    SET schema_name = CONCAT('tenant_', tenant_code);
    
    START TRANSACTION;
    
    -- 创建Schema
    SET @sql = CONCAT('CREATE SCHEMA IF NOT EXISTS ', schema_name);
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    -- 创建用户表
    SET @sql = CONCAT('CREATE TABLE IF NOT EXISTS ', schema_name, '.users (
        id VARCHAR(50) PRIMARY KEY,
        username VARCHAR(100) NOT NULL UNIQUE,
        password VARCHAR(255) NOT NULL,
        email VARCHAR(255),
        phone VARCHAR(20),
        full_name VARCHAR(100),
        status VARCHAR(20) DEFAULT ''ACTIVE'',
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        created_by VARCHAR(50),
        updated_by VARCHAR(50)
    )');
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    -- 创建角色表
    SET @sql = CONCAT('CREATE TABLE IF NOT EXISTS ', schema_name, '.roles (
        id VARCHAR(50) PRIMARY KEY,
        role_name VARCHAR(100) NOT NULL,
        role_code VARCHAR(100) NOT NULL UNIQUE,
        description TEXT,
        status VARCHAR(20) DEFAULT ''ACTIVE'',
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        created_by VARCHAR(50),
        updated_by VARCHAR(50)
    )');
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    -- 创建权限表
    SET @sql = CONCAT('CREATE TABLE IF NOT EXISTS ', schema_name, '.permissions (
        id VARCHAR(50) PRIMARY KEY,
        permission_name VARCHAR(100) NOT NULL,
        permission_code VARCHAR(100) NOT NULL UNIQUE,
        resource VARCHAR(100),
        action VARCHAR(50),
        description TEXT,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        created_by VARCHAR(50),
        updated_by VARCHAR(50)
    )');
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    -- 创建用户角色关联表
    SET @sql = CONCAT('CREATE TABLE IF NOT EXISTS ', schema_name, '.user_roles (
        id VARCHAR(50) PRIMARY KEY,
        user_id VARCHAR(50) NOT NULL,
        role_id VARCHAR(50) NOT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        created_by VARCHAR(50),
        UNIQUE KEY uk_user_role (user_id, role_id)
    )');
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    -- 创建角色权限关联表
    SET @sql = CONCAT('CREATE TABLE IF NOT EXISTS ', schema_name, '.role_permissions (
        id VARCHAR(50) PRIMARY KEY,
        role_id VARCHAR(50) NOT NULL,
        permission_id VARCHAR(50) NOT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        created_by VARCHAR(50),
        UNIQUE KEY uk_role_permission (role_id, permission_id)
    )');
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    -- 创建部门表
    SET @sql = CONCAT('CREATE TABLE IF NOT EXISTS ', schema_name, '.departments (
        id VARCHAR(50) PRIMARY KEY,
        dept_name VARCHAR(100) NOT NULL,
        dept_code VARCHAR(100) NOT NULL UNIQUE,
        parent_id VARCHAR(50),
        level INTEGER DEFAULT 1,
        sort_order INTEGER DEFAULT 0,
        status VARCHAR(20) DEFAULT ''ACTIVE'',
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        created_by VARCHAR(50),
        updated_by VARCHAR(50)
    )');
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    COMMIT;
END //
DELIMITER ;

-- 删除租户Schema存储过程
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS DropTenantSchema(IN tenant_code VARCHAR(100))
BEGIN
    DECLARE schema_name VARCHAR(150);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    
    SET schema_name = CONCAT('tenant_', tenant_code);
    
    START TRANSACTION;
    
    -- 删除Schema
    SET @sql = CONCAT('DROP SCHEMA IF EXISTS ', schema_name);
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
    
    COMMIT;
END //
DELIMITER ;

-- ========================================
-- 显示创建结果
-- ========================================
SELECT 'Platform metadata database initialized successfully!' as message;
SELECT COUNT(*) as tenant_count FROM tenants WHERE deleted = 0;
SELECT COUNT(*) as config_count FROM tenant_configs WHERE enabled = 1;
SELECT COUNT(*) as template_count FROM industry_templates;

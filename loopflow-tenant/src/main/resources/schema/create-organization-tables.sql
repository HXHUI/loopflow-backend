-- ============================================
-- 组织权限管理表创建脚本
-- ============================================

-- 部门表
CREATE TABLE IF NOT EXISTS sys_departments (
    id VARCHAR(64) PRIMARY KEY,
    dept_name VARCHAR(100) NOT NULL,
    dept_code VARCHAR(100) NOT NULL UNIQUE,
    parent_id VARCHAR(64),
    level INTEGER DEFAULT 1,
    sort_order INTEGER DEFAULT 0,
    manager_id VARCHAR(64),
    description TEXT,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(64),
    updated_by VARCHAR(64),
    deleted INTEGER DEFAULT 0
);

-- 用户部门关联表
CREATE TABLE IF NOT EXISTS sys_user_departments (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    dept_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, dept_id)
);

-- 权限表
CREATE TABLE IF NOT EXISTS sys_permissions (
    id VARCHAR(64) PRIMARY KEY,
    permission_code VARCHAR(100) NOT NULL UNIQUE,
    permission_name VARCHAR(100) NOT NULL,
    resource VARCHAR(200),
    action VARCHAR(50),
    category VARCHAR(50),
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 角色权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permissions (
    id VARCHAR(64) PRIMARY KEY,
    role_id VARCHAR(64) NOT NULL,
    permission_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES sys_permissions(id) ON DELETE CASCADE
);

-- 部门表索引
CREATE INDEX IF NOT EXISTS idx_sys_departments_code ON sys_departments(dept_code);
-- CREATE INDEX IF NOT EXISTS idx_sys_departments_parent ON sys_departments(parent_id);
CREATE INDEX IF NOT EXISTS idx_sys_departments_manager ON sys_departments(manager_id);
CREATE INDEX IF NOT EXISTS idx_sys_departments_status ON sys_departments(status);

-- 用户部门关联表索引
CREATE INDEX IF NOT EXISTS idx_user_departments_user ON sys_user_departments(user_id);
CREATE INDEX IF NOT EXISTS idx_user_departments_dept ON sys_user_departments(dept_id);

-- 权限表索引
CREATE INDEX IF NOT EXISTS idx_permissions_code ON sys_permissions(permission_code);
CREATE INDEX IF NOT EXISTS idx_permissions_category ON sys_permissions(category);

-- 角色权限关联表索引
CREATE INDEX IF NOT EXISTS idx_role_permissions_role ON sys_role_permissions(role_id);
CREATE INDEX IF NOT EXISTS idx_role_permissions_permission ON sys_role_permissions(permission_id);


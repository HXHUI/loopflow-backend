package com.loopflow.tenant.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.ArrayList;

/**
 * Schema管理服务
 * 负责创建和管理租户PostgreSQL数据库Schema
 */
@Service
public class SchemaManagementService {
    
    @Autowired
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;
    
    @Autowired
    private ResourceLoader resourceLoader;
    
    /**
     * 规范化schema名称，确保只包含一个tenant前缀
     */
    private String normalizeSchemaName(String tenantCode) {
        String normalized = tenantCode.toLowerCase();
        if (normalized.startsWith("tenant_")) {
            return normalized;
        } else {
            return "tenant_" + normalized;
        }
    }
    
    /**
     * 从resources目录加载并执行SQL文件（粗粒度的顺序保障：先执行CREATE TABLE，再执行其余，比如CREATE INDEX）
     */
    private void executeSqlFile(String sqlFilePath) throws IOException {
        executeSqlFile(sqlFilePath, false);
    }

    private void executeSqlFile(String sqlFilePath, boolean ignoreOthersErrors) throws IOException {
        Resource resource = resourceLoader.getResource("classpath:" + sqlFilePath);
        try (InputStream inputStream = resource.getInputStream()) {
            String sql = StreamUtils.copyToString(inputStream, StandardCharsets.UTF_8);
            String[] raw = sql.split(";");
            List<String> tables = new ArrayList<>();
            List<String> others = new ArrayList<>();
            for (String s : raw) {
                String stmt = s.trim();
                if (stmt.isEmpty() || stmt.startsWith("--")) continue;
                // 去除前导注释行再判断
                String normalized = stmt.replaceAll("(?m)^--.*\n?", "").trim();
                // 去除可能存在的 UTF-8 BOM
                if (!normalized.isEmpty() && normalized.charAt(0) == '\uFEFF') {
                    normalized = normalized.substring(1).trim();
                }
                if (normalized.isEmpty()) continue;
                String upper = normalized.toUpperCase();
                if (upper.startsWith("CREATE TABLE")) {
                    tables.add(normalized);
                } else {
                    others.add(normalized);
                }
            }
            // 先建表：在当前schema内执行
            for (String stmt : tables) {
                execInSchema(currentSchema, stmt);
            }
            // 再执行其它（索引、插入等）
            for (String stmt : others) {
                try {
                    execInSchema(currentSchema, stmt);
                } catch (Exception ignore) {
                    if (!ignoreOthersErrors) {
                        throw new RuntimeException("执行SQL失败(others): " + stmt, ignore);
                    }
                }
            }
        }
    }

    /**
     * 兜底：确保 sys_user 表存在（防止某些环境下脚本首语句被 BOM 干扰导致未创建）
     */
    private void ensureUserTable() {
        String ddl = """
            CREATE TABLE IF NOT EXISTS sys_user (
                id VARCHAR(64) PRIMARY KEY,
                username VARCHAR(50) NOT NULL UNIQUE,
                password VARCHAR(100) NOT NULL,
                email VARCHAR(100) UNIQUE,
                phone VARCHAR(20),
                real_name VARCHAR(50),
                status VARCHAR(20) DEFAULT 'ACTIVE',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                created_by VARCHAR(50),
                updated_by VARCHAR(50)
            )
            """;
        try {
            execInSchema(currentSchema, ddl);
        } catch (Exception ignore) {
        }
    }

    // 跟踪当前要操作的schema（在 createTenantSchema 开始时设置）
    private String currentSchema;

    private void execInSchema(String schema, String stmt) {
        tenantJdbcTemplate.execute((ConnectionCallback<Void>) con -> {
            try (Statement s = con.createStatement()) {
                s.execute("SET search_path TO \"" + schema + "\" , public");
                try {
                    s.execute(stmt);
                } catch (Exception ex) {
                    throw new RuntimeException("执行SQL失败: " + stmt, ex);
                }
            }
            return null;
        });
    }

    private void updateInSchema(String schema, String sql, Object... args) {
        tenantJdbcTemplate.execute((ConnectionCallback<Void>) con -> {
            try (Statement set = con.createStatement()) {
                set.execute("SET search_path TO \"" + schema + "\" , public");
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    ps.setObject(i + 1, args[i]);
                }
                try {
                    ps.executeUpdate();
                } catch (Exception ex) {
                    throw new RuntimeException("执行SQL失败: " + sql, ex);
                }
            }
            return null;
        });
    }

    private List<String> queryForListInSchema(String schema, String sql) {
        return tenantJdbcTemplate.execute((ConnectionCallback<List<String>>) con -> {
            try (Statement set = con.createStatement()) {
                set.execute("SET search_path TO \"" + schema + "\", public");
            }
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                List<String> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
                return list;
            }
        });
    }
    
    /**
     * 创建租户Schema
     * @param tenantCode 租户代码
     * @param industryTemplate 行业模板
     * @param contactPerson 联系人姓名
     * @param contactEmail 联系人邮箱
     * @param contactPhone 联系人手机
     * @param adminPassword 管理员密码
     */
    public void createTenantSchema(String tenantCode, String industryTemplate, String contactPerson, String contactEmail, String contactPhone, String adminPassword) {
        // 规范化schema名称，确保只包含一个tenant前缀
        String schemaName = normalizeSchemaName(tenantCode);
        this.currentSchema = schemaName;
        
        try {
            // 1. 创建PostgreSQL Schema
            createSchemaSafely(schemaName);
            
            // 3. 创建基础表结构
            createBasicTables();
            
            // 4. 根据行业模板初始化数据
            initTenantData(tenantCode, industryTemplate, contactPerson, contactEmail, contactPhone, adminPassword);
            
            // 5. 重置搜索路径
            tenantJdbcTemplate.execute("SET search_path TO public");
            
        } catch (Exception e) {
            // 如果创建失败，尝试清理
            try {
                dropTenantSchema(tenantCode);
            } catch (Exception cleanupException) {
                // 忽略清理异常
            }
            throw new RuntimeException("创建租户Schema失败: " + e.getMessage(), e);
        }
    }

    private void createSchemaSafely(String schemaName) {
        try {
            String createSchemaSql = "CREATE SCHEMA IF NOT EXISTS \"" + schemaName + "\"";
            tenantJdbcTemplate.execute(createSchemaSql);
        } catch (Exception ex) {
            // 进一步诊断数据库类型与版本，帮助排错
            String dbProduct = "unknown";
            String dbVersion = "unknown";
            try {
                dbVersion = tenantJdbcTemplate.queryForObject("select version()", String.class);
            } catch (Exception ignore) {}
            throw new RuntimeException("创建Schema失败, schema=" + schemaName + ", dbVersion=" + dbVersion + ", cause=" + ex.getMessage(), ex);
        }
    }
    
    /**
     * 创建基础表结构
     */
    private void createBasicTables() {
        // 1) 基础表（用户、角色、用户角色）
        String ddlSysUser = """
            CREATE TABLE IF NOT EXISTS sys_user (
                id VARCHAR(64) PRIMARY KEY,
                username VARCHAR(50) NOT NULL UNIQUE,
                password VARCHAR(100) NOT NULL,
                email VARCHAR(100) UNIQUE,
                phone VARCHAR(20),
                real_name VARCHAR(50),
                status VARCHAR(20) DEFAULT 'ACTIVE',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                created_by VARCHAR(50),
                updated_by VARCHAR(50)
            )
        """;
        String ddlSysRole = """
            CREATE TABLE IF NOT EXISTS sys_role (
                id VARCHAR(64) PRIMARY KEY,
                role_name VARCHAR(50) NOT NULL,
                role_code VARCHAR(50) NOT NULL UNIQUE,
                description VARCHAR(200),
                status VARCHAR(20) DEFAULT 'ACTIVE',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        String ddlSysUserRole = """
            CREATE TABLE IF NOT EXISTS sys_user_role (
                id VARCHAR(64) PRIMARY KEY,
                user_id VARCHAR(64) NOT NULL,
                role_id VARCHAR(64) NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(user_id, role_id)
            )
        """;
        execInSchema(currentSchema, ddlSysUser);
        execInSchema(currentSchema, ddlSysRole);
        execInSchema(currentSchema, ddlSysUserRole);

        // 兜底：补充上级字段（如不存在）
        String addManagerCol = """
            DO $$
            BEGIN
                IF NOT EXISTS (
                    SELECT 1 FROM information_schema.columns
                    WHERE table_schema = current_schema()
                      AND table_name = 'sys_user'
                      AND column_name = 'manager_user_id'
                ) THEN
                    ALTER TABLE sys_user ADD COLUMN manager_user_id VARCHAR(64);
                END IF;
            END $$;
        """;
        execInSchema(currentSchema, addManagerCol);

        // 基础表索引
        createBasicTableIndexes();

        // 2) 组织权限表
        createOrganizationTables();

        // 3) 示例/默认数据（权限点等），与组织表相关联（代码执行，更稳健）
        initDefaultPermissions();

        // 4) 元数据表
        createMetadataTables();
    }

    private void createBasicTableIndexes() {
        // 确保相关表已存在
        if (tableExists(currentSchema, "sys_user")) {
            execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_user_username ON sys_user(username)");
            execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_user_email ON sys_user(email)");
        }
        if (tableExists(currentSchema, "sys_role")) {
            execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_role_code ON sys_role(role_code)");
        }
    }

    private boolean tableExists(String schema, String table) {
        String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = ?";
        Integer cnt = tenantJdbcTemplate.queryForObject(sql, Integer.class, schema, table);
        return cnt != null && cnt > 0;
    }
    
    /**
     * 创建组织权限管理表
     * 从SQL文件加载并执行
     */
    private void createOrganizationTables() {
        // 部门表
        String ddlDepartments = """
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
            )
        """;
        // 用户部门关联
        String ddlUserDepartments = """
            CREATE TABLE IF NOT EXISTS sys_user_departments (
                id VARCHAR(64) PRIMARY KEY,
                user_id VARCHAR(64) NOT NULL,
                dept_id VARCHAR(64) NOT NULL,
                is_primary BOOLEAN DEFAULT FALSE,
                position VARCHAR(100),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (user_id, dept_id)
            )
        """;
        // 权限表
        String ddlPermissions = """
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
            )
        """;
        // 角色权限关联
        String ddlRolePermissions = """
            CREATE TABLE IF NOT EXISTS sys_role_permissions (
                id VARCHAR(64) PRIMARY KEY,
                role_id VARCHAR(64) NOT NULL,
                permission_id VARCHAR(64) NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (role_id, permission_id)
            )
        """;
        execInSchema(currentSchema, ddlDepartments);
        execInSchema(currentSchema, ddlUserDepartments);
        execInSchema(currentSchema, ddlPermissions);
        execInSchema(currentSchema, ddlRolePermissions);

        // 索引
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_sys_departments_code ON sys_departments(dept_code)");
        // 可选的父索引如需开启再放开
        // execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_sys_departments_parent ON sys_departments(parent_id)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_sys_departments_manager ON sys_departments(manager_id)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_sys_departments_status ON sys_departments(status)");

        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_user_departments_user ON sys_user_departments(user_id)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_user_departments_dept ON sys_user_departments(dept_id)");

        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_permissions_code ON sys_permissions(permission_code)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_permissions_category ON sys_permissions(category)");
        
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_role_permissions_role ON sys_role_permissions(role_id)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_role_permissions_permission ON sys_role_permissions(permission_id)");
    }
    
    /**
     * 创建元数据管理表 - 三层分离架构
     * 从SQL文件加载并执行
     */
    private void createMetadataTables() {
        // 字段定义（全局字段库）
        String ddlFieldDefinitions = """
            CREATE TABLE IF NOT EXISTS field_definitions (
                id VARCHAR(50) PRIMARY KEY,
                code VARCHAR(100) NOT NULL UNIQUE,
                name VARCHAR(100) NOT NULL,
                data_type VARCHAR(50) NOT NULL,
                data_format VARCHAR(100),
                validation_rules JSON,
                computed_expression JSON,
                default_value VARCHAR(500),
                reference_object_type VARCHAR(100),
                reference_display_field VARCHAR(100),
                category VARCHAR(100),
                tags JSONB DEFAULT '[]'::jsonb,
                description TEXT,
                status VARCHAR(20) DEFAULT 'ACTIVE',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        // 对象定义
        String ddlObjectDefinitions = """
            CREATE TABLE IF NOT EXISTS object_definitions (
                id VARCHAR(64) PRIMARY KEY,
                code VARCHAR(100) NOT NULL UNIQUE,
                name VARCHAR(200) NOT NULL,
                description TEXT,
                category VARCHAR(50),
                object_category VARCHAR(50),
                options JSONB,
                status VARCHAR(20) DEFAULT 'ACTIVE',
                workflow_definition_key VARCHAR(255),
                workflow_enabled BOOLEAN DEFAULT FALSE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        // 对象-字段 关系
        String ddlObjectFieldRelations = """
            CREATE TABLE IF NOT EXISTS object_field_relations (
                id VARCHAR(64) PRIMARY KEY,
                object_id VARCHAR(64) NOT NULL,
                field_id VARCHAR(64) NOT NULL,
                is_required BOOLEAN DEFAULT FALSE,
                display_order INTEGER DEFAULT 0,
                field_options JSONB,
                UNIQUE(object_id, field_id)
            )
        """;
        // 表单布局
        String ddlFormLayouts = """
            CREATE TABLE IF NOT EXISTS form_layouts (
                id VARCHAR(64) PRIMARY KEY,
                object_id VARCHAR(64) NOT NULL,
                layout JSONB NOT NULL,
                version INTEGER DEFAULT 1,
                name VARCHAR(200),
                description TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        // 列表配置（与表单布局解耦）
        String ddlObjectListConfigs = """
            CREATE TABLE IF NOT EXISTS object_list_configs (
                id VARCHAR(64) PRIMARY KEY,
                object_id VARCHAR(64) NOT NULL,
                list_key VARCHAR(100) NOT NULL,
                name VARCHAR(200) NOT NULL,
                is_default BOOLEAN DEFAULT FALSE,
                options JSONB,
                columns JSONB,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(object_id, list_key)
            )
        """;

        execInSchema(currentSchema, ddlFieldDefinitions);
        execInSchema(currentSchema, ddlObjectDefinitions);
        execInSchema(currentSchema, ddlObjectFieldRelations);
        execInSchema(currentSchema, ddlFormLayouts);
        execInSchema(currentSchema, ddlObjectListConfigs);

        // 为已存在的表添加/修正字段（兼容已有租户）
        try {
            // 检查并添加 status 字段（如果不存在）
            String addStatusColumn = """
                DO $$ 
                BEGIN
                    IF NOT EXISTS (
                        SELECT 1 FROM information_schema.columns 
                        WHERE table_schema = current_schema() 
                        AND table_name = 'field_definitions' 
                        AND column_name = 'status'
                    ) THEN
                        ALTER TABLE field_definitions ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE';
                    END IF;
                END $$;
            """;
            execInSchema(currentSchema, addStatusColumn);
            
            // 将 tags 列从 JSON/文本 修改为 JSONB（如需），并设置默认值
            String migrateTagsToJsonb = """
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1 FROM information_schema.columns 
                        WHERE table_schema = current_schema() 
                          AND table_name = 'field_definitions' 
                          AND column_name = 'tags' 
                          AND data_type <> 'jsonb'
                    ) THEN
                        ALTER TABLE field_definitions 
                          ALTER COLUMN tags DROP DEFAULT,
                          ALTER COLUMN tags TYPE JSONB USING 
                            CASE 
                              WHEN tags IS NULL THEN '[]'::jsonb
                              WHEN pg_typeof(tags)::text = 'json' THEN tags::jsonb
                              ELSE to_jsonb(tags)
                            END,
                          ALTER COLUMN tags SET DEFAULT '[]'::jsonb;
                    END IF;
                END $$;
            """;
            execInSchema(currentSchema, migrateTagsToJsonb);
        } catch (Exception e) {
            // 如果迁移失败，不影响表创建（字段可能已存在或表不存在）
            System.out.println("为 field_definitions 表添加 status 字段时出错（可忽略）: " + e.getMessage());
        }

        // 索引
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_field_code ON field_definitions(code)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_field_category ON field_definitions(category)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_field_tags ON field_definitions USING GIN (tags)");

        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_object_code ON object_definitions(code)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_object_category ON object_definitions(category)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_object_status ON object_definitions(status)");

        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_obj_field_object ON object_field_relations(object_id)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_obj_field_field ON object_field_relations(field_id)");

        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_form_layout_object ON form_layouts(object_id)");
        execInSchema(currentSchema, "CREATE INDEX IF NOT EXISTS idx_obj_list_object ON object_list_configs(object_id)");
    }
    
    /**
     * 创建元数据表索引
     * 注意：索引已在SQL文件中定义，此方法已不需要
     */
    private void createMetadataIndexes() {
        // 索引创建已移至 create-tenant-schema.sql 文件中
    }
    
    /**
     * 根据行业模板初始化租户数据
     */
    private void initTenantData(String tenantCode, String industryTemplate, String contactPerson, String contactEmail, String contactPhone, String adminPassword) {
        // 初始化组织权限管理数据（内含管理员用户/角色/权限/部门等初始化）
        initOrganizationData(contactPerson, contactEmail, contactPhone, adminPassword);
        
        // 根据行业模板初始化元数据
        initMetadataByTemplate(industryTemplate);
    }
    
    /**
     * 初始化组织权限管理数据
     */
    private void initOrganizationData(String contactPerson, String contactEmail, String contactPhone, String adminPassword) {
        // 创建根部门
        String insertRootDepartment = """
            INSERT INTO sys_departments (id, dept_name, dept_code, "level", description, status, deleted) 
            VALUES ('root_dept', '公司总部', 'ROOT', 1, '公司根部门', 'ACTIVE', 0)
            ON CONFLICT (id) DO NOTHING
            """;
        execInSchema(currentSchema, insertRootDepartment);
        
        // 在租户业务数据库中创建管理员用户（与平台主数据库同步）
        String adminUsername;
        if (contactEmail != null && !contactEmail.trim().isEmpty()) {
            // 使用邮箱前缀作为用户名
            adminUsername = contactEmail.split("@")[0];
        } else {
            // 使用联系人姓名作为用户名
            adminUsername = contactPerson != null ? contactPerson : "admin";
        }
        
        String adminPasswordToUse = adminPassword != null ? adminPassword : "123456";
        String adminEmailToUse = contactEmail != null ? contactEmail : "admin@tenant.com";
        String adminRealName = contactPerson != null ? contactPerson : "系统管理员";
        
        // 兜底：确保 sys_user 表已存在
        ensureUserTable();

        // 创建管理员用户
        String insertAdminUserInTenant = """
            INSERT INTO sys_user (id, username, password, email, real_name, phone, status) 
            VALUES ('admin_user', ?, ?, ?, ?, ?, 'ACTIVE')
            ON CONFLICT DO NOTHING
            """;
        updateInSchema(currentSchema, insertAdminUserInTenant, adminUsername, adminPasswordToUse, adminEmailToUse, adminRealName, contactPhone);
        
        // 创建管理员角色
        String insertAdminRoleInTenant = """
            INSERT INTO sys_role (id, role_name, role_code, description, status) 
            VALUES ('admin_role', '系统管理员', 'ADMIN', '系统管理员角色', 'ACTIVE')
            ON CONFLICT (role_code) DO NOTHING
            """;
        execInSchema(currentSchema, insertAdminRoleInTenant);
        
        // 关联管理员用户和角色
        String insertUserRoleInTenant = """
            INSERT INTO sys_user_role (id, user_id, role_id) 
            VALUES ('admin_user_role', 'admin_user', 'admin_role')
            ON CONFLICT DO NOTHING
            """;
        execInSchema(currentSchema, insertUserRoleInTenant);
        
        // 创建默认权限点
        initDefaultPermissions();
        
        // 为管理员角色分配所有权限
        assignPermissionsToAdminRole();
        
        // 将管理员用户分配到根部门
        String insertUserDepartment = """
            INSERT INTO sys_user_departments (id, user_id, dept_id, is_primary, position) 
            VALUES ('admin_user_dept', 'admin_user', 'root_dept', true, '系统管理员')
            ON CONFLICT (user_id, dept_id) DO NOTHING
            """;
        execInSchema(currentSchema, insertUserDepartment);
    }
    
    /**
     * 初始化默认权限点
     */
    private void initDefaultPermissions() {
        String[] permissions = {
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_user_view', '查看用户', 'user:view', 'user', 'view', '查看用户信息', 'USER')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_user_create', '创建用户', 'user:create', 'user', 'create', '创建新用户', 'USER')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_user_edit', '编辑用户', 'user:edit', 'user', 'edit', '编辑用户信息', 'USER')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_user_delete', '删除用户', 'user:delete', 'user', 'delete', '删除用户', 'USER')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_dept_view', '查看部门', 'department:view', 'department', 'view', '查看部门信息', 'DEPARTMENT')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_dept_create', '创建部门', 'department:create', 'department', 'create', '创建新部门', 'DEPARTMENT')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_dept_edit', '编辑部门', 'department:edit', 'department', 'edit', '编辑部门信息', 'DEPARTMENT')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_dept_delete', '删除部门', 'department:delete', 'department', 'delete', '删除部门', 'DEPARTMENT')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_role_view', '查看角色', 'role:view', 'role', 'view', '查看角色信息', 'ROLE')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_role_create', '创建角色', 'role:create', 'role', 'create', '创建新角色', 'ROLE')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_role_edit', '编辑角色', 'role:edit', 'role', 'edit', '编辑角色信息', 'ROLE')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_role_delete', '删除角色', 'role:delete', 'role', 'delete', '删除角色', 'ROLE')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_permission_view', '查看权限', 'permission:view', 'permission', 'view', '查看权限信息', 'PERMISSION')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_metadata_view', '查看元数据', 'metadata:view', 'metadata', 'view', '查看元数据信息', 'METADATA')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_metadata_create', '创建元数据', 'metadata:create', 'metadata', 'create', '创建元数据', 'METADATA')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_metadata_edit', '编辑元数据', 'metadata:edit', 'metadata', 'edit', '编辑元数据', 'METADATA')",
            "INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category) VALUES ('perm_metadata_delete', '删除元数据', 'metadata:delete', 'metadata', 'delete', '删除元数据', 'METADATA')"
        };
        for (String sql : permissions) {
            execInSchema(currentSchema, sql + " ON CONFLICT (id) DO NOTHING");
        }
    }
    
    /**
     * 为管理员角色分配所有权限
     */
    private void assignPermissionsToAdminRole() {
        // 获取所有权限ID
        String selectPermissions = "SELECT id FROM sys_permissions";
        List<String> permissionIds = queryForListInSchema(currentSchema, selectPermissions);
        
        // 为管理员角色分配所有权限
        for (String permissionId : permissionIds) {
            String insertRolePermission = """
                INSERT INTO sys_role_permissions (id, role_id, permission_id) 
                VALUES (?, 'admin_role', ?)
                ON CONFLICT (role_id, permission_id) DO NOTHING
                """;
            String rolePermissionId = "admin_role_" + permissionId;
            updateInSchema(currentSchema, insertRolePermission, rolePermissionId, permissionId);
        }
    }
    
    /**
     * 根据行业模板初始化元数据
     */
    private void initMetadataByTemplate(String industryTemplate) {
        switch (industryTemplate.toUpperCase()) {
            case "MANUFACTURING":
                initManufacturingTemplate();
                break;
            case "RETAIL":
                initRetailTemplate();
                break;
            case "FINANCE":
                initFinanceTemplate();
                break;
            case "HEALTHCARE":
                initHealthcareTemplate();
                break;
            default:
                initDefaultTemplate();
                break;
        }
    }
    
    /**
     * 初始化制造业模板
     */
    private void initManufacturingTemplate() {
        // 使用新三层架构的字段
        String insertProductObject = """
            INSERT INTO object_definitions (id, code, name, description, category, object_category) 
            VALUES ('product_obj', 'Product', '产品', '产品信息管理', 'MANUFACTURING', 'MASTER')
            ON CONFLICT (id) DO NOTHING
            """;
        execInSchema(currentSchema, insertProductObject);
    }
    
    /**
     * 初始化零售业模板
     */
    private void initRetailTemplate() {
        String insertCustomerObject = """
            INSERT INTO object_definitions (id, code, name, description, category, object_category) 
            VALUES ('customer_obj', 'Customer', '客户', '客户信息管理', 'RETAIL', 'MASTER')
            ON CONFLICT (id) DO NOTHING
            """;
        execInSchema(currentSchema, insertCustomerObject);
    }
    
    /**
     * 初始化金融业模板
     */
    private void initFinanceTemplate() {
        String insertAccountObject = """
            INSERT INTO object_definitions (id, code, name, description, category, object_category) 
            VALUES ('account_obj', 'Account', '账户', '账户信息管理', 'FINANCE', 'MASTER')
            ON CONFLICT (id) DO NOTHING
            """;
        execInSchema(currentSchema, insertAccountObject);
    }
    
    /**
     * 初始化医疗业模板
     */
    private void initHealthcareTemplate() {
        String insertPatientObject = """
            INSERT INTO object_definitions (id, code, name, description, category, object_category) 
            VALUES ('patient_obj', 'Patient', '患者', '患者信息管理', 'HEALTHCARE', 'MASTER')
            ON CONFLICT (id) DO NOTHING
            """;
        execInSchema(currentSchema, insertPatientObject);
    }
    
    /**
     * 初始化默认模板
     */
    private void initDefaultTemplate() {
        // 创建通用对象定义（使用新三层架构的字段）
        String insertGenericObject = """
            INSERT INTO object_definitions (id, code, name, description, category, object_category) 
            VALUES ('generic_obj', 'GenericObject', '通用对象', '通用对象管理', 'GENERAL', 'MASTER')
            ON CONFLICT (id) DO NOTHING
            """;
        execInSchema(currentSchema, insertGenericObject);
        
        // 注意：新的三层架构不再使用attribute_definitions表
        // 对象与字段的关系通过object_field_relations表维护
        // 字段定义存储在field_definitions表中（全局字段库）
    }
    
    /**
     * 删除租户Schema
     */
    public void dropTenantSchema(String tenantCode) {
        String schemaName = normalizeSchemaName(tenantCode);
        String dropSchemaSql = "DROP SCHEMA IF EXISTS \"" + schemaName + "\" CASCADE";
        tenantJdbcTemplate.execute(dropSchemaSql);
    }
    
    /**
     * 检查Schema是否存在
     */
    public boolean schemaExists(String tenantCode) {
        String schemaName = normalizeSchemaName(tenantCode);
        String checkSql = "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?";
        Integer count = tenantJdbcTemplate.queryForObject(checkSql, Integer.class, schemaName);
        return count != null && count > 0;
    }
}

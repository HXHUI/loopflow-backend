package com.loopflow.tenant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 租户Schema管理控制器
 * 提供租户Schema管理的REST API接口
 */
@RestController
@RequestMapping("/api/v1/tenant-schema")
@CrossOrigin(origins = "*")
public class TenantSchemaController {

    @Autowired
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;

    /**
     * 为现有租户添加部门表
     */
    @PostMapping("/{tenantCode}/add-departments")
    public ResponseEntity<Map<String, Object>> addDepartmentsTable(@PathVariable("tenantCode") String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 设置搜索路径到租户Schema
            String schemaName = "tenant_" + tenantCode.toLowerCase();
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            // 创建部门表
            String createDepartmentsTable = """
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
            tenantJdbcTemplate.execute(createDepartmentsTable);
            
            // 创建部门表索引
            tenantJdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_sys_departments_code ON sys_departments(dept_code)");
            tenantJdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_sys_departments_parent ON sys_departments(parent_id)");
            tenantJdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_sys_departments_manager ON sys_departments(manager_id)");
            tenantJdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_sys_departments_status ON sys_departments(status)");
            
            // 插入根部门
            String insertRootDepartment = """
                INSERT INTO sys_departments (id, dept_name, dept_code, level, description, status, deleted) 
                VALUES ('root_dept', '公司总部', 'ROOT', 1, '公司根部门', 'ACTIVE', 0)
                ON CONFLICT (id) DO NOTHING
                """;
            tenantJdbcTemplate.execute(insertRootDepartment);
            
            result.put("success", true);
            result.put("message", "部门表创建成功");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "创建部门表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 检查租户Schema中的表
     */
    @GetMapping("/{tenantCode}/tables")
    public ResponseEntity<Map<String, Object>> checkTenantTables(@PathVariable("tenantCode") String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 设置搜索路径到租户Schema
            String schemaName = "tenant_" + tenantCode.toLowerCase();
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            // 查询所有表
            String sql = """
                SELECT table_name 
                FROM information_schema.tables 
                WHERE table_schema = ?
                ORDER BY table_name
                """;
            
            java.util.List<String> tables = tenantJdbcTemplate.queryForList(sql, String.class, schemaName);
            
            result.put("success", true);
            result.put("data", tables);
            result.put("schema", schemaName);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "检查表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}

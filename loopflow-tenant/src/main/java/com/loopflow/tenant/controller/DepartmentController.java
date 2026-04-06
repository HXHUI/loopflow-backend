package com.loopflow.tenant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.ArgumentPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 部门管理控制器
 * 提供部门管理的REST API接口
 */
@RestController
@RequestMapping("/api/v1/departments")
@CrossOrigin(origins = "*")
public class DepartmentController {

    @Autowired
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;

    private void useSchema(String schema) {
        String normalized = (schema == null) ? "public" : schema.toLowerCase();
        tenantJdbcTemplate.execute("SET search_path TO " + normalized + ", public");
    }

    private String resolveTenant(String header) {
        if (header == null || header.isBlank()) throw new IllegalArgumentException("X-Tenant-Code header is required");
        return header;
    }

    /**
     * 获取租户部门列表（从请求头解析）
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listDepartmentsByHeader(@RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            // 先检查表是否存在
            String checkTableSql = """
                SELECT COUNT(*) 
                FROM information_schema.tables 
                WHERE table_schema = ? AND table_name = 'sys_departments'
                """;
            // 检查表是否存在（简化检查，直接查询）
            String sql = """
                SELECT 
                    id, dept_name, dept_code, parent_id, level, sort_order,
                    manager_id, description, status, created_at, updated_at
                FROM sys_departments 
                WHERE deleted = 0
                ORDER BY level, sort_order, created_at
                """;
            
            List<Map<String, Object>> departments = tenantJdbcTemplate.queryForList(sql);
            
            result.put("success", true);
            result.put("records", departments);
            result.put("total", departments.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取部门列表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取租户部门列表（兼容旧接口）
     */
    @GetMapping("/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> getTenantDepartments(@PathVariable("tenantCode") String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            useSchema(tenantCode);
            String sql = """
                SELECT 
                    id, dept_name, dept_code, parent_id, level, sort_order,
                    manager_id, description, status, created_at, updated_at
                FROM sys_departments 
                WHERE deleted = 0
                ORDER BY level, sort_order, created_at
                """;
            
            List<Map<String, Object>> departments = tenantJdbcTemplate.queryForList(sql);
            result.put("success", true);
            result.put("records", departments);
            result.put("total", departments.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取部门列表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 创建部门（从请求头解析）
     */
    @PostMapping(value = "", consumes = "application/json")
    public ResponseEntity<Map<String, Object>> createDepartmentByHeader(
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        return createDepartment(resolveTenant(tenantHeader), request);
    }

    /**
     * 自动生成部门编码
     * 规则：DEPT + 时间戳后8位 + 随机4位数字
     * 注意：调用此方法前必须已经调用 useSchema(tenantCode)
     */
    private String generateDeptCode() {
        String baseCode;
        int attempt = 0;
        do {
            // 使用时间戳后8位 + 随机4位数字
            long timestamp = System.currentTimeMillis();
            String timestampStr = String.valueOf(timestamp);
            String last8 = timestampStr.substring(Math.max(0, timestampStr.length() - 8));
            int random = (int)(Math.random() * 10000);
            baseCode = "DEPT" + last8 + String.format("%04d", random);
            attempt++;
            
            // 检查是否已存在（schema 已在调用前设置）
            String checkSql = "SELECT COUNT(*) FROM sys_departments WHERE dept_code = ? AND deleted = 0";
            Integer count = tenantJdbcTemplate.queryForObject(checkSql, Integer.class, baseCode);
            if (count == null || count == 0) {
                break;
            }
        } while (attempt < 10); // 最多尝试10次
        
        return baseCode;
    }

    /**
     * 创建部门（兼容旧接口）
     */
    @PostMapping("/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> createDepartment(
            @PathVariable("tenantCode") String tenantCode,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            useSchema(tenantCode);
            
            String deptName = (String) request.get("deptName");
            String deptCode = (String) request.get("deptCode");
            String parentId = (String) request.get("parentId");
            String managerId = (String) request.get("managerId");
            String description = (String) request.get("description");
            
            if (deptName == null || deptName.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "部门名称不能为空");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 如果前端没有传入部门编码，则自动生成
            if (deptCode == null || deptCode.trim().isEmpty()) {
                deptCode = generateDeptCode();
            } else {
                // 如果传入了编码，检查是否已存在
                String checkSql = "SELECT COUNT(*) FROM sys_departments WHERE dept_code = ? AND deleted = 0";
                Integer count = tenantJdbcTemplate.queryForObject(checkSql, Integer.class, deptCode);
                if (count != null && count > 0) {
                    result.put("success", false);
                    result.put("message", "部门编码已存在");
                    return ResponseEntity.badRequest().body(result);
                }
            }
            
            // 计算层级
            int level = 1;
            if (parentId != null && !parentId.trim().isEmpty() && !"root_dept".equals(parentId)) {
                String levelSql = "SELECT level FROM sys_departments WHERE id = ? AND deleted = 0";
                try {
                    Integer parentLevel = tenantJdbcTemplate.queryForObject(levelSql, Integer.class, parentId);
                    if (parentLevel != null) {
                        level = parentLevel + 1;
                    }
                } catch (Exception e) {
                    // 如果父部门不存在，设为根部门
                    parentId = null;
                    level = 1;
                }
            } else {
                parentId = null;
            }
            
            // 插入部门
            String insertSql = """
                INSERT INTO sys_departments (
                    id, dept_name, dept_code, parent_id, level, sort_order,
                    manager_id, description, status, created_at, updated_at, created_by, updated_by, deleted
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            String deptId = UUID.randomUUID().toString().replace("-", "");
            LocalDateTime now = LocalDateTime.now();
            
            tenantJdbcTemplate.update(insertSql,
                deptId,
                deptName,
                deptCode,
                parentId,
                level,
                0, // sort_order
                managerId,
                description,
                "ACTIVE",
                now,
                now,
                "system",
                "system",
                0 // deleted
            );
            
            result.put("success", true);
            result.put("message", "部门创建成功");
            result.put("departmentId", deptId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "创建部门失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 更新部门（从请求头解析）
     */
    @PutMapping("/{departmentId}")
    public ResponseEntity<Map<String, Object>> updateDepartmentByHeader(
            @PathVariable("departmentId") String departmentId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        return updateDepartment(departmentId, resolveTenant(tenantHeader), request);
    }

    /**
     * 更新部门（兼容旧接口）
     */
    @PutMapping("/{departmentId}/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> updateDepartment(
            @PathVariable("departmentId") String departmentId,
            @PathVariable("tenantCode") String tenantCode,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            useSchema(tenantCode);
            
            String deptName = (String) request.get("deptName");
            String deptCode = (String) request.get("deptCode");
            String parentId = (String) request.get("parentId");
            String managerId = (String) request.get("managerId");
            String description = (String) request.get("description");
            String status = (String) request.get("status");
            
            StringBuilder sql = new StringBuilder("UPDATE sys_departments SET updated_at = ?, updated_by = ?");
            List<Object> params = new java.util.ArrayList<>();
            params.add(LocalDateTime.now());
            params.add("system");
            
            if (deptName != null) {
                sql.append(", dept_name = ?");
                params.add(deptName);
            }
            if (deptCode != null) {
                sql.append(", dept_code = ?");
                params.add(deptCode);
            }
            if (parentId != null) {
                sql.append(", parent_id = ?");
                params.add(parentId);
            }
            if (managerId != null) {
                sql.append(", manager_id = ?");
                params.add(managerId);
            }
            if (description != null) {
                sql.append(", description = ?");
                params.add(description);
            }
            if (status != null) {
                sql.append(", status = ?");
                params.add(status);
            }
            
            sql.append(" WHERE id = ? AND deleted = 0");
            params.add(departmentId);
            
            int updated = tenantJdbcTemplate.update(sql.toString(), params.toArray());
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "部门更新成功");
            } else {
                result.put("success", false);
                result.put("message", "部门不存在或更新失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新部门失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 删除部门（从请求头解析）
     */
    @DeleteMapping("/{departmentId}")
    public ResponseEntity<Map<String, Object>> deleteDepartmentByHeader(
            @PathVariable("departmentId") String departmentId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        return deleteDepartment(departmentId, resolveTenant(tenantHeader));
    }

    /**
     * 删除部门（兼容旧接口）
     */
    @DeleteMapping("/{departmentId}/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> deleteDepartment(
            @PathVariable("departmentId") String departmentId,
            @PathVariable("tenantCode") String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            useSchema(tenantCode);
            
            // 检查是否有子部门
            String checkChildrenSql = "SELECT COUNT(*) FROM sys_departments WHERE parent_id = ? AND deleted = 0";
            Integer childrenCount = tenantJdbcTemplate.queryForObject(checkChildrenSql, Integer.class, departmentId);
            
            if (childrenCount != null && childrenCount > 0) {
                result.put("success", false);
                result.put("message", "该部门下有子部门，无法删除");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 软删除部门
            String deleteSql = "UPDATE sys_departments SET deleted = 1, updated_at = ?, updated_by = ? WHERE id = ? AND deleted = 0";
            int updated = tenantJdbcTemplate.update(deleteSql, LocalDateTime.now(), "system", departmentId);
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "部门删除成功");
            } else {
                result.put("success", false);
                result.put("message", "部门不存在或删除失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除部门失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取部门详情
     */
    @GetMapping("/{departmentId}/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> getDepartmentDetail(
            @PathVariable("departmentId") String departmentId,
            @PathVariable("tenantCode") String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            useSchema(tenantCode);
            
            String sql = """
                SELECT 
                    id, dept_name, dept_code, parent_id, level, sort_order,
                    manager_id, description, status, created_at, updated_at
                FROM sys_departments 
                WHERE id = ? AND deleted = 0
                """;
            
            Map<String, Object> department = tenantJdbcTemplate.queryForMap(sql, departmentId);
            
            result.put("success", true);
            result.put("data", department);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取部门详情失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 递归获取所有下级部门的ID（包括自身）
     * 使用迭代方式避免递归CTE的兼容性问题
     */
    private java.util.Set<String> getAllSubDepartmentIds(String departmentId, JdbcTemplate jdbcTemplate) {
        java.util.Set<String> deptIds = new java.util.HashSet<>();
        deptIds.add(departmentId); // 包括当前部门
        
        // 使用迭代方式查询所有下级部门（避免递归CTE兼容性问题）
        java.util.Set<String> currentLevel = new java.util.HashSet<>();
        currentLevel.add(departmentId);
        
        while (!currentLevel.isEmpty()) {
            // 查询当前层级的下级部门
            java.util.List<String> currentLevelList = new java.util.ArrayList<>(currentLevel);
            StringBuilder phBuilder = new StringBuilder();
            for (int i = 0; i < currentLevelList.size(); i++) {
                if (i > 0) phBuilder.append(",");
                phBuilder.append("?");
            }
            String placeholders = phBuilder.toString();
            
            String sql = "SELECT id FROM sys_departments WHERE parent_id IN (" + placeholders + ") AND deleted = 0";
            
            Object[] params = currentLevelList.toArray(new String[0]);
            ArgumentPreparedStatementSetter pss = new ArgumentPreparedStatementSetter(params);
            List<Map<String, Object>> subDepts = jdbcTemplate.query(sql, pss, 
                (rs, rowNum) -> {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", rs.getString("id"));
                    return row;
                });
            
            // 准备下一轮查询的部门ID
            currentLevel.clear();
            for (Map<String, Object> dept : subDepts) {
                String deptId = (String) dept.get("id");
                if (!deptIds.contains(deptId)) {
                    deptIds.add(deptId);
                    currentLevel.add(deptId);
                }
            }
        }
        
        return deptIds;
    }

    /**
     * 获取部门成员列表（从请求头解析），包括所有下级部门的成员
     */
    @GetMapping("/{departmentId}/members")
    public ResponseEntity<Map<String, Object>> getDepartmentMembers(
            @PathVariable("departmentId") String departmentId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            // 获取所有下级部门的ID（包括当前部门）
            java.util.Set<String> allDeptIdsSet = getAllSubDepartmentIds(departmentId, tenantJdbcTemplate);
            
            if (allDeptIdsSet.isEmpty()) {
                result.put("success", true);
                result.put("records", Collections.emptyList());
                result.put("total", 0);
                // 获取当前部门的 manager_id
                String managerSql = "SELECT manager_id FROM sys_departments WHERE id = ? AND deleted = 0";
                try {
                    String managerId = tenantJdbcTemplate.queryForObject(managerSql, String.class, departmentId);
                    result.put("managerId", managerId);
                } catch (Exception e) {
                    result.put("managerId", null);
                }
                return ResponseEntity.ok(result);
            }
            
            // 获取当前部门的 manager_id
            String managerSql = "SELECT manager_id FROM sys_departments WHERE id = ? AND deleted = 0";
            String managerId = null;
            try {
                managerId = tenantJdbcTemplate.queryForObject(managerSql, String.class, departmentId);
            } catch (Exception e) {
                // 忽略错误
            }
            result.put("managerId", managerId);
            
            // 转换为List以便正确传递参数
            java.util.List<String> allDeptIds = new java.util.ArrayList<>(allDeptIdsSet);
            
            // 构建IN子句的占位符
            StringBuilder placeholdersBuilder = new StringBuilder();
            for (int i = 0; i < allDeptIds.size(); i++) {
                if (i > 0) placeholdersBuilder.append(",");
                placeholdersBuilder.append("?");
            }
            String placeholders = placeholdersBuilder.toString();
            
            // 查询部门成员基本信息，包括部门名称
            // 注意：sys_user 表没有 deleted 列，使用 status 过滤活跃用户
            String sql = "SELECT u.id, u.username, u.real_name, u.email, u.phone, u.status, " +
                        "ud.is_primary, ud.dept_id, d.dept_name " +
                        "FROM sys_user u " +
                        "JOIN sys_user_departments ud ON u.id = ud.user_id " +
                        "JOIN sys_departments d ON ud.dept_id = d.id " +
                        "WHERE ud.dept_id IN (" + placeholders + ") AND u.status = 'ACTIVE' " +
                        "ORDER BY d.dept_name, ud.is_primary DESC, u.username ASC";
            
            // 使用 ArgumentPreparedStatementSetter 确保参数正确传递
            Object[] params = allDeptIds.toArray(new String[0]);
            ArgumentPreparedStatementSetter pss = new ArgumentPreparedStatementSetter(params);
            
            RowMapper<Map<String, Object>> rowMapper = (rs, rowNum) -> {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getString("id"));
                row.put("username", rs.getString("username"));
                row.put("real_name", rs.getString("real_name"));
                row.put("email", rs.getString("email"));
                row.put("phone", rs.getString("phone"));
                row.put("status", rs.getString("status"));
                // 处理布尔值，可能存储为整数或布尔类型
                Object isPrimaryObj = rs.getObject("is_primary");
                if (isPrimaryObj instanceof Boolean) {
                    row.put("is_primary", isPrimaryObj);
                } else if (isPrimaryObj instanceof Number) {
                    row.put("is_primary", ((Number) isPrimaryObj).intValue() != 0);
                } else {
                    row.put("is_primary", false);
                }
                row.put("dept_id", rs.getString("dept_id"));
                row.put("dept_name", rs.getString("dept_name"));
                return row;
            };
            
            List<Map<String, Object>> members = tenantJdbcTemplate.query(sql, pss, rowMapper);
            
            // 为每个成员查询角色信息
            for (Map<String, Object> member : members) {
                String userId = (String) member.get("id");
                
                // 查询用户的角色
                // 注意：sys_role 表没有 deleted 列，只使用 status 过滤
                String roleSql = """
                    SELECT r.id, r.role_name, r.role_code, r.description
                    FROM sys_role r
                    JOIN sys_user_role ur ON r.id = ur.role_id
                    WHERE ur.user_id = ? AND r.status = 'ACTIVE'
                    ORDER BY r.created_at ASC
                    """;
                
                List<Map<String, Object>> roles = tenantJdbcTemplate.queryForList(roleSql, userId);
                member.put("roles", roles);
            }
            
            result.put("success", true);
            result.put("records", members);
            result.put("total", members.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取部门成员失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 设置部门负责人（从请求头解析）
     */
    @PutMapping("/{departmentId}/manager/{userId}")
    public ResponseEntity<Map<String, Object>> setDepartmentManager(
            @PathVariable("departmentId") String departmentId,
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            // 验证部门是否存在
            String checkDeptSql = "SELECT COUNT(*) FROM sys_departments WHERE id = ? AND deleted = 0";
            Integer deptExists = tenantJdbcTemplate.queryForObject(checkDeptSql, Integer.class, departmentId);
            if (deptExists == null || deptExists == 0) {
                result.put("success", false);
                result.put("message", "部门不存在");
                return ResponseEntity.status(404).body(result);
            }
            
            // 验证用户是否存在
            String checkUserSql = "SELECT COUNT(*) FROM sys_user WHERE id = ? AND status = 'ACTIVE'";
            Integer userExists = tenantJdbcTemplate.queryForObject(checkUserSql, Integer.class, userId);
            if (userExists == null || userExists == 0) {
                result.put("success", false);
                result.put("message", "用户不存在或不是活跃状态");
                return ResponseEntity.status(404).body(result);
            }
            
            // 验证用户是否属于该部门
            String checkMemberSql = "SELECT COUNT(*) FROM sys_user_departments WHERE user_id = ? AND dept_id = ?";
            Integer isMember = tenantJdbcTemplate.queryForObject(checkMemberSql, Integer.class, userId, departmentId);
            if (isMember == null || isMember == 0) {
                result.put("success", false);
                result.put("message", "该用户不属于此部门");
                return ResponseEntity.status(400).body(result);
            }
            
            // 更新部门负责人
            String updateSql = "UPDATE sys_departments SET manager_id = ?, updated_at = ?, updated_by = ? WHERE id = ? AND deleted = 0";
            int updated = tenantJdbcTemplate.update(updateSql, userId, LocalDateTime.now(), "system", departmentId);
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "设置部门负责人成功");
            } else {
                result.put("success", false);
                result.put("message", "更新失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "设置部门负责人失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 移除部门负责人（从请求头解析）
     */
    @DeleteMapping("/{departmentId}/manager")
    public ResponseEntity<Map<String, Object>> removeDepartmentManager(
            @PathVariable("departmentId") String departmentId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            // 移除部门负责人（设置为null）
            String updateSql = "UPDATE sys_departments SET manager_id = NULL, updated_at = ?, updated_by = ? WHERE id = ? AND deleted = 0";
            int updated = tenantJdbcTemplate.update(updateSql, LocalDateTime.now(), "system", departmentId);
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "移除部门负责人成功");
            } else {
                result.put("success", false);
                result.put("message", "更新失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "移除部门负责人失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 添加部门成员（从请求头解析）
     */
    @PostMapping("/{departmentId}/members")
    public ResponseEntity<Map<String, Object>> addDepartmentMembers(
            @PathVariable("departmentId") String departmentId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            @SuppressWarnings("unchecked")
            List<String> userIds = (List<String>) request.getOrDefault("userIds", Collections.emptyList());
            Boolean isPrimary = (Boolean) request.getOrDefault("isPrimary", false);
            
            int addedCount = 0;
            for (String userId : userIds) {
                // 检查是否已存在
                String checkSql = "SELECT COUNT(*) FROM sys_user_departments WHERE user_id = ? AND dept_id = ?";
                Integer exists = tenantJdbcTemplate.queryForObject(checkSql, Integer.class, userId, departmentId);
                
                if (exists == null || exists == 0) {
                    String id = UUID.randomUUID().toString().replace("-", "");
                    tenantJdbcTemplate.update(
                        "INSERT INTO sys_user_departments (id, user_id, dept_id, is_primary, created_at) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)",
                        id, userId, departmentId, isPrimary
                    );
                    addedCount++;
                }
            }
            
            result.put("success", true);
            result.put("message", "添加成员成功");
            result.put("addedCount", addedCount);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "添加部门成员失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 移除部门成员（从请求头解析）
     */
    @DeleteMapping("/{departmentId}/members/{userId}")
    public ResponseEntity<Map<String, Object>> removeDepartmentMember(
            @PathVariable("departmentId") String departmentId,
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            int deleted = tenantJdbcTemplate.update(
                "DELETE FROM sys_user_departments WHERE user_id = ? AND dept_id = ?",
                userId, departmentId
            );
            
            result.put("success", deleted > 0);
            result.put("message", deleted > 0 ? "移除成员成功" : "成员不存在");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "移除部门成员失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}

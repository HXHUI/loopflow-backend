package com.loopflow.tenant.controller;

import com.loopflow.tenant.service.PlatformUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 用户管理控制器
 * 提供用户管理的REST API接口
 */
@RestController
@RequestMapping("/api/v1/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private PlatformUserService platformUserService;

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
     * 获取租户用户列表（从请求头解析租户）
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listUsersByHeader(@RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            // 查询用户列表，包含部门和角色信息
            String sql = """
                SELECT 
                    u.id, u.username, u.email, u.real_name, u.phone, u.status, u.created_at,
                    STRING_AGG(DISTINCT d.dept_name, ', ') as dept_names,
                    STRING_AGG(DISTINCT r.role_name, ', ') as role_names
                FROM sys_user u
                LEFT JOIN sys_user_departments ud ON u.id = ud.user_id AND ud.is_primary = true
                LEFT JOIN sys_departments d ON ud.dept_id = d.id
                LEFT JOIN sys_user_role ur ON u.id = ur.user_id
                LEFT JOIN sys_role r ON ur.role_id = r.id
                GROUP BY u.id, u.username, u.email, u.real_name, u.phone, u.status, u.created_at
                ORDER BY u.created_at DESC
                """;
            
            List<Map<String, Object>> users = tenantJdbcTemplate.queryForList(sql);
            
            result.put("success", true);
            result.put("records", users);
            result.put("total", users.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取用户列表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // 旧接口 /api/v1/users/tenant/{tenantCode} 已废弃

    /**
     * 创建新用户
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createUser(@RequestHeader("X-Tenant-Code") String tenantHeader,
                                                          @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            String username = (String) request.get("username");
            String email = (String) request.get("email");
            String phone = (String) request.get("phone");
            String realName = (String) request.get("realName");
            String password = (String) request.get("password");
            String userType = (String) request.getOrDefault("userType", "USER");

            if (tenantCode == null || username == null || email == null || phone == null || realName == null || password == null) {
                result.put("success", false);
                result.put("message", "必填字段不能为空");
                return ResponseEntity.badRequest().body(result);
            }

            useSchema(tenantCode);
            
            // 检查用户名是否已存在
            String checkUsernameSql = "SELECT COUNT(*) FROM sys_user WHERE username = ?";
            Integer usernameExists = tenantJdbcTemplate.queryForObject(checkUsernameSql, Integer.class, username);
            
            if (usernameExists != null && usernameExists > 0) {
                result.put("success", false);
                result.put("message", "用户名已存在");
                return ResponseEntity.badRequest().body(result);
            }
            
            // 生成用户ID
            String userId = java.util.UUID.randomUUID().toString().replace("-", "");
            
            // 在租户业务数据库中创建用户
            String insertUserSql = """
                INSERT INTO sys_user (id, username, password, email, real_name, phone, status, created_at) 
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', CURRENT_TIMESTAMP)
                """;
            
            tenantJdbcTemplate.update(insertUserSql, userId, username, password, email, realName, phone);
            
            result.put("success", true);
            result.put("message", "用户创建成功");
            result.put("userId", userId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "创建用户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> updateUser(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            String email = (String) request.get("email");
            String phone = (String) request.get("phone");
            String realName = (String) request.get("realName");
            String status = (String) request.get("status");
            
            StringBuilder sql = new StringBuilder("UPDATE sys_user SET updated_at = CURRENT_TIMESTAMP");
            java.util.List<Object> params = new java.util.ArrayList<>();
            
            if (email != null) {
                sql.append(", email = ?");
                params.add(email);
            }
            if (phone != null) {
                sql.append(", phone = ?");
                params.add(phone);
            }
            if (realName != null) {
                sql.append(", real_name = ?");
                params.add(realName);
            }
            if (status != null) {
                sql.append(", status = ?");
                params.add(status);
            }
            
            sql.append(" WHERE id = ?");
            params.add(userId);
            
            int updated = tenantJdbcTemplate.update(sql.toString(), params.toArray());
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "用户信息更新成功");
            } else {
                result.put("success", false);
                result.put("message", "用户不存在或更新失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新用户信息失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 重置用户密码
     */
    @PostMapping("/{userId}/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            String newPassword = (String) request.get("newPassword");
            
            if (newPassword == null || newPassword.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "新密码不能为空");
                return ResponseEntity.badRequest().body(result);
            }

            useSchema(tenantCode);
            
            String sql = "UPDATE sys_user SET password = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            int updated = tenantJdbcTemplate.update(sql, newPassword, userId);
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "密码重置成功");
            } else {
                result.put("success", false);
                result.put("message", "密码重置失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "重置密码失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 启用/禁用用户
     */
    @PutMapping("/{userId}/status")
    public ResponseEntity<Map<String, Object>> updateUserStatus(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            String status = (String) request.get("status");
            
            if (status == null || (!status.equals("ACTIVE") && !status.equals("INACTIVE"))) {
                result.put("success", false);
                result.put("message", "状态值无效，必须是ACTIVE或INACTIVE");
                return ResponseEntity.badRequest().body(result);
            }

            useSchema(tenantCode);
            
            String sql = "UPDATE sys_user SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            int updated = tenantJdbcTemplate.update(sql, status, userId);
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "用户状态更新成功");
            } else {
                result.put("success", false);
                result.put("message", "用户状态更新失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新用户状态失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> deleteUser(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            // 软删除用户（设置状态为INACTIVE而不是物理删除）
            String sql = "UPDATE sys_user SET status = 'INACTIVE', updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            int updated = tenantJdbcTemplate.update(sql, userId);
            
            if (updated > 0) {
                result.put("success", true);
                result.put("message", "用户删除成功");
            } else {
                result.put("success", false);
                result.put("message", "用户不存在或删除失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除用户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> getUserDetail(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            String sql = """
                SELECT 
                    u.id, u.username, u.email, u.real_name, u.phone, u.status, u.created_at,
                    r.role_name, r.role_code,
                    d.dept_name
                FROM sys_user u
                LEFT JOIN sys_user_role ur ON u.id = ur.user_id
                LEFT JOIN sys_role r ON ur.role_id = r.id
                LEFT JOIN sys_user_departments ud ON u.id = ud.user_id AND ud.is_primary = true
                LEFT JOIN sys_departments d ON ud.dept_id = d.id
                WHERE u.id = ?
                """;
            
            Map<String, Object> user = tenantJdbcTemplate.queryForMap(sql, userId);
            
            result.put("success", true);
            result.put("data", user);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取用户详情失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取用户的部门关联
     */
    @GetMapping("/{userId}/departments")
    public ResponseEntity<Map<String, Object>> getUserDepartments(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            String sql = """
                SELECT d.id, d.dept_name, d.dept_code, ud.is_primary
                FROM sys_user_departments ud
                JOIN sys_departments d ON ud.dept_id = d.id
                WHERE ud.user_id = ?
                """;
            
            List<Map<String, Object>> departments = tenantJdbcTemplate.queryForList(sql, userId);
            result.put("success", true);
            result.put("records", departments);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取用户部门失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 设置用户的部门关联
     */
    @PostMapping("/{userId}/departments")
    public ResponseEntity<Map<String, Object>> setUserDepartments(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            @SuppressWarnings("unchecked")
            List<String> departmentIds = (List<String>) request.getOrDefault("departmentIds", Collections.emptyList());
            String primaryDeptId = (String) request.get("primaryDepartmentId");
            
            // 删除旧关联
            tenantJdbcTemplate.update("DELETE FROM sys_user_departments WHERE user_id = ?", userId);
            
            // 创建新关联
            for (String deptId : departmentIds) {
                String id = UUID.randomUUID().toString().replace("-", "");
                boolean isPrimary = primaryDeptId != null && primaryDeptId.equals(deptId);
                tenantJdbcTemplate.update(
                    "INSERT INTO sys_user_departments (id, user_id, dept_id, is_primary, created_at) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)",
                    id, userId, deptId, isPrimary
                );
            }
            
            result.put("success", true);
            result.put("message", "用户部门设置成功");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "设置用户部门失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取用户的角色关联
     */
    @GetMapping("/{userId}/roles")
    public ResponseEntity<Map<String, Object>> getUserRoles(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            String sql = """
                SELECT r.id, r.role_name, r.role_code
                FROM sys_user_role ur
                JOIN sys_role r ON ur.role_id = r.id
                WHERE ur.user_id = ?
                """;
            
            List<Map<String, Object>> roles = tenantJdbcTemplate.queryForList(sql, userId);
            result.put("success", true);
            result.put("records", roles);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取用户角色失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 设置用户的角色关联
     */
    @PostMapping("/{userId}/roles")
    public ResponseEntity<Map<String, Object>> setUserRoles(
            @PathVariable("userId") String userId,
            @RequestHeader("X-Tenant-Code") String tenantHeader,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode = resolveTenant(tenantHeader);
            useSchema(tenantCode);
            
            @SuppressWarnings("unchecked")
            List<String> roleIds = (List<String>) request.getOrDefault("roleIds", Collections.emptyList());
            
            // 删除旧关联
            tenantJdbcTemplate.update("DELETE FROM sys_user_role WHERE user_id = ?", userId);
            
            // 创建新关联
            for (String roleId : roleIds) {
                String id = UUID.randomUUID().toString().replace("-", "");
                tenantJdbcTemplate.update(
                    "INSERT INTO sys_user_role (id, user_id, role_id, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)",
                    id, userId, roleId
                );
            }
            
            result.put("success", true);
            result.put("message", "用户角色设置成功");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "设置用户角色失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}

package com.loopflow.tenant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/roles")
@CrossOrigin(origins = "*")
public class RoleController {

    @Autowired
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;

    // 统一规则：不自动添加前缀，直接使用传入的租户代码作为 schema 名称
    private String schema(String tenantCode) { return tenantCode; }

    private void useSchema(String schema) {
        // Postgres 标识符不加引号会自动折叠为小写；为避免大小写导致的 schema 未找到，这里使用不带引号的小写形式
        String normalized = (schema == null) ? "public" : schema.toLowerCase();
        tenantJdbcTemplate.execute("SET search_path TO " + normalized + ", public");
    }

    private String resolveTenant(String header) {
        if (header == null || header.isBlank()) throw new IllegalArgumentException("X-Tenant-Code header is required");
        return header;
    }

    // --------- 无租户码URL：从请求头 X-Tenant-Code 解析 ---------
    @GetMapping
    public ResponseEntity<Map<String, Object>> listRolesByHeader(@RequestHeader("X-Tenant-Code") String tenantHeader) {
        return listRoles(resolveTenant(tenantHeader));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createRoleByHeader(@RequestHeader("X-Tenant-Code") String tenantHeader, @RequestBody Map<String, Object> body) {
        return createRole(resolveTenant(tenantHeader), body);
    }

    @PutMapping("/{roleId}")
    public ResponseEntity<Map<String, Object>> updateRoleByHeader(@PathVariable("roleId") String roleId, @RequestHeader("X-Tenant-Code") String tenantHeader, @RequestBody Map<String, Object> body) {
        return updateRole(roleId, resolveTenant(tenantHeader), body);
    }

    @DeleteMapping("/{roleId}")
    public ResponseEntity<Map<String, Object>> deleteRoleByHeader(@PathVariable("roleId") String roleId, @RequestHeader("X-Tenant-Code") String tenantHeader) {
        return deleteRole(roleId, resolveTenant(tenantHeader));
    }

    @GetMapping("/{roleId}/members")
    public ResponseEntity<Map<String, Object>> getRoleMembersByHeader(@PathVariable("roleId") String roleId, @RequestHeader("X-Tenant-Code") String tenantHeader) {
        return getRoleMembers(roleId, resolveTenant(tenantHeader));
    }

    @PostMapping("/{roleId}/members")
    public ResponseEntity<Map<String, Object>> setRoleMembersByHeader(@PathVariable("roleId") String roleId, @RequestHeader("X-Tenant-Code") String tenantHeader, @RequestBody Map<String, Object> body) {
        return setRoleMembers(roleId, resolveTenant(tenantHeader), body);
    }

    @GetMapping("/permissions")
    public ResponseEntity<Map<String, Object>> listPermissionsByHeader(@RequestHeader("X-Tenant-Code") String tenantHeader, @RequestParam(value = "roleId", required = false) String roleId) {
        return listPermissions(resolveTenant(tenantHeader), roleId);
    }

    @PostMapping("/{roleId}/permissions")
    public ResponseEntity<Map<String, Object>> setRolePermissionsByHeader(@PathVariable("roleId") String roleId, @RequestHeader("X-Tenant-Code") String tenantHeader, @RequestBody Map<String, Object> body) {
        return setRolePermissions(roleId, resolveTenant(tenantHeader), body);
    }

    @GetMapping("/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> listRoles(@PathVariable("tenantCode") String tenantCode) {
        Map<String, Object> res = new HashMap<>();
        try {
            useSchema(schema(tenantCode));
            List<Map<String, Object>> roles = tenantJdbcTemplate.queryForList("SELECT id, role_name, role_code, description, status, created_at FROM sys_role ORDER BY created_at DESC");
            res.put("success", true);
            res.put("records", roles);
            res.put("total", roles.size());
            return ResponseEntity.ok(res);
        } catch (Exception e) {
            res.put("success", false);
            res.put("message", "获取角色失败: " + e.getMessage());
            return ResponseEntity.status(500).body(res);
        }
    }

    @PostMapping("/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> createRole(@PathVariable("tenantCode") String tenantCode, @RequestBody Map<String, Object> body) {
        Map<String, Object> res = new HashMap<>();
        try {
            useSchema(schema(tenantCode));
            String name = (String) body.get("roleName");
            String code = (String) body.get("roleCode");
            String desc = (String) body.get("description");
            if (name == null || code == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "roleName/roleCode 必填"));
            }
            String id = UUID.randomUUID().toString().replace("-", "");
            tenantJdbcTemplate.update("INSERT INTO sys_role(id, role_name, role_code, description, status, created_at) VALUES (?, ?, ?, ?, 'ACTIVE', ?)",
                    id, name, code, desc, LocalDateTime.now());
            return ResponseEntity.ok(Map.of("success", true, "id", id));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "创建角色失败: " + e.getMessage()));
        }
    }

    @PutMapping("/{roleId}/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> updateRole(@PathVariable("roleId") String roleId, @PathVariable("tenantCode") String tenantCode, @RequestBody Map<String, Object> body) {
        try {
            useSchema(schema(tenantCode));
            StringBuilder sql = new StringBuilder("UPDATE sys_role SET updated_at = CURRENT_TIMESTAMP");
            List<Object> params = new ArrayList<>();
            if (body.containsKey("roleName")) { sql.append(", role_name = ?"); params.add(body.get("roleName")); }
            if (body.containsKey("roleCode")) { sql.append(", role_code = ?"); params.add(body.get("roleCode")); }
            if (body.containsKey("description")) { sql.append(", description = ?"); params.add(body.get("description")); }
            if (body.containsKey("status")) { sql.append(", status = ?"); params.add(body.get("status")); }
            sql.append(" WHERE id = ?");
            params.add(roleId);
            int n = tenantJdbcTemplate.update(sql.toString(), params.toArray());
            return ResponseEntity.ok(Map.of("success", n>0));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "更新角色失败: " + e.getMessage()));
        }
    }

    @DeleteMapping("/{roleId}/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> deleteRole(@PathVariable("roleId") String roleId, @PathVariable("tenantCode") String tenantCode) {
        try {
            useSchema(schema(tenantCode));
            int n1 = tenantJdbcTemplate.update("DELETE FROM sys_user_role WHERE role_id = ?", roleId);
            int n2 = tenantJdbcTemplate.update("DELETE FROM sys_role_permissions WHERE role_id = ?", roleId);
            int n3 = tenantJdbcTemplate.update("DELETE FROM sys_role WHERE id = ?", roleId);
            return ResponseEntity.ok(Map.of("success", n3>0, "removedMembers", n1, "removedPerms", n2));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "删除角色失败: " + e.getMessage()));
        }
    }

    @GetMapping("/{roleId}/members/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> getRoleMembers(@PathVariable("roleId") String roleId, @PathVariable("tenantCode") String tenantCode) {
        try {
            useSchema(schema(tenantCode));
            String sql = "SELECT u.id, u.username, u.real_name, u.email FROM sys_user u JOIN sys_user_role ur ON u.id=ur.user_id WHERE ur.role_id = ?";
            List<Map<String, Object>> list = tenantJdbcTemplate.queryForList(sql, roleId);
            return ResponseEntity.ok(Map.of("success", true, "records", list, "total", list.size()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "查询失败: " + e.getMessage()));
        }
    }

    @PostMapping("/{roleId}/members/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> setRoleMembers(@PathVariable("roleId") String roleId, @PathVariable("tenantCode") String tenantCode, @RequestBody Map<String, Object> body) {
        try {
            useSchema(schema(tenantCode));
            List<String> userIds = (List<String>) body.getOrDefault("userIds", Collections.emptyList());
            if (userIds == null) userIds = Collections.emptyList();
            // 清空后重建（简单可靠）
            tenantJdbcTemplate.update("DELETE FROM sys_user_role WHERE role_id = ?", roleId);
            for (String uid : userIds) {
                String id = UUID.randomUUID().toString().replace("-", "");
                tenantJdbcTemplate.update("INSERT INTO sys_user_role(id, user_id, role_id, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)", id, uid, roleId);
            }
            return ResponseEntity.ok(Map.of("success", true, "count", userIds.size()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "设置成员失败: " + e.getMessage()));
        }
    }

    @GetMapping("/permissions/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> listPermissions(@PathVariable("tenantCode") String tenantCode, @RequestParam(value="roleId", required=false) String roleId) {
        try {
            useSchema(schema(tenantCode));
            List<Map<String, Object>> perms = tenantJdbcTemplate.queryForList("SELECT id, permission_code, permission_name, resource, action, category FROM sys_permissions ORDER BY category, permission_code");
            Map<String, Object> res = new HashMap<>();
            res.put("success", true);
            res.put("records", perms);
            if (roleId != null) {
                List<String> checked = tenantJdbcTemplate.queryForList("SELECT permission_id FROM sys_role_permissions WHERE role_id = ?", String.class, roleId);
                res.put("checked", checked);
            }
            return ResponseEntity.ok(res);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "获取权限失败: " + e.getMessage()));
        }
    }

    @PostMapping("/{roleId}/permissions/tenant/{tenantCode}")
    public ResponseEntity<Map<String, Object>> setRolePermissions(@PathVariable("roleId") String roleId, @PathVariable("tenantCode") String tenantCode, @RequestBody Map<String, Object> body) {
        try {
            useSchema(schema(tenantCode));
            List<String> permissionIds = (List<String>) body.getOrDefault("permissionIds", Collections.emptyList());
            tenantJdbcTemplate.update("DELETE FROM sys_role_permissions WHERE role_id = ?", roleId);
            for (String pid : permissionIds) {
                String id = UUID.randomUUID().toString().replace("-", "");
                tenantJdbcTemplate.update("INSERT INTO sys_role_permissions(id, role_id, permission_id, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)", id, roleId, pid);
            }
            return ResponseEntity.ok(Map.of("success", true, "count", permissionIds.size()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "设置权限失败: " + e.getMessage()));
        }
    }
}



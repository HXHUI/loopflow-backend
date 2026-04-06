package com.loopflow.tenant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 面向工作流解析器的用户查询接口（稳定、最小）
 */
@RestController
@RequestMapping("/tenant-api/users")
public class UserQueryController {

    @Autowired
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;

    private String schema(String tenantCode) { return "tenant_" + tenantCode.toLowerCase(); }
    private void useSchema(String schema) { tenantJdbcTemplate.execute("SET search_path TO \"" + schema + "\", public"); }

    @GetMapping("/byRole")
    public ResponseEntity<?> byRole(@RequestParam String tenantCode, @RequestParam String roleCode) {
        try {
            useSchema(schema(tenantCode));
            String sql = "SELECT u.id, u.username, u.real_name FROM sys_user u JOIN sys_user_role ur ON u.id=ur.user_id JOIN sys_role r ON ur.role_id=r.id WHERE r.role_code = ? AND u.status='ACTIVE'";
            List<Map<String, Object>> list = tenantJdbcTemplate.queryForList(sql, roleCode);
            return ResponseEntity.ok(Map.of("success", true, "records", list));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping("/byDept")
    public ResponseEntity<?> byDept(@RequestParam String tenantCode, @RequestParam String deptId, @RequestParam(defaultValue = "true") boolean includeChildren) {
        try {
            useSchema(schema(tenantCode));
            List<String> deptIds;
            if (includeChildren) {
                String cte = """
                    WITH RECURSIVE dept_tree AS (
                      SELECT id FROM sys_departments WHERE id = ? AND deleted = 0
                      UNION ALL
                      SELECT d.id FROM sys_departments d INNER JOIN dept_tree t ON d.parent_id = t.id WHERE d.deleted = 0
                    ) SELECT id FROM dept_tree
                """;
                deptIds = tenantJdbcTemplate.queryForList(cte, String.class, deptId);
            } else {
                deptIds = Collections.singletonList(deptId);
            }
            String inClause = String.join(",", java.util.Collections.nCopies(deptIds.size(), "?"));
            String sql = "SELECT u.id, u.username, u.real_name FROM sys_user u JOIN sys_user_departments ud ON u.id=ud.user_id WHERE ud.dept_id IN (" + inClause + ") AND u.status='ACTIVE'";
            List<Map<String, Object>> list = tenantJdbcTemplate.queryForList(sql, deptIds.toArray());
            return ResponseEntity.ok(Map.of("success", true, "records", list));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping("/superior")
    public ResponseEntity<?> superior(@RequestParam String tenantCode, @RequestParam String userId, @RequestParam(defaultValue = "1") int level) {
        try {
            useSchema(schema(tenantCode));
            String sql = "WITH RECURSIVE sup(id, lvl) AS ( SELECT manager_user_id, 1 FROM sys_user WHERE id = ? UNION ALL SELECT u.manager_user_id, s.lvl+1 FROM sys_user u JOIN sup s ON u.id = s.id WHERE s.lvl < ? ) SELECT id FROM sup WHERE id IS NOT NULL ORDER BY lvl DESC LIMIT 1";
            List<String> ids = tenantJdbcTemplate.queryForList(sql, String.class, userId, level);
            if (ids.isEmpty()) return ResponseEntity.ok(Map.of("success", true, "records", Collections.emptyList()));
            String getUser = "SELECT id, username, real_name FROM sys_user WHERE id = ? AND status='ACTIVE'";
            Map<String, Object> u = tenantJdbcTemplate.queryForMap(getUser, ids.get(0));
            return ResponseEntity.ok(Map.of("success", true, "records", java.util.List.of(u)));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}



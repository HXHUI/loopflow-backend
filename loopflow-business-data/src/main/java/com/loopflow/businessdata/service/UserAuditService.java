package com.loopflow.businessdata.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户审计信息服务
 * 用于查询用户的部门和角色信息
 */
@Service
public class UserAuditService {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    /**
     * 获取用户的审计信息（部门ID和角色ID）
     * 
     * @param userId 用户ID
     * @param schemaName 租户schema名称
     * @return 包含userId、deptId、roleId的Map，如果没有部门或角色，对应字段为NULL
     */
    public Map<String, String> getUserAuditInfo(String userId, String schemaName) {
        if (userId == null || userId.trim().isEmpty()) {
            return new HashMap<>();
        }
        
        // 注意：调用此方法时，search_path应该已经在事务中设置好了
        // 如果不在事务中，才需要设置search_path
        // 为了安全，我们仍然设置，但使用try-catch避免影响已有事务
        try {
            // 设置schema（如果已在事务中设置，此操作会被忽略）
            jdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
        } catch (Exception e) {
            // 如果事务已中止，直接返回空结果，避免进一步失败
            if (e.getMessage() != null && e.getMessage().contains("current transaction is aborted")) {
                Map<String, String> auditInfo = new HashMap<>();
                auditInfo.put("userId", userId);
                auditInfo.put("deptId", null);
                auditInfo.put("roleId", null);
                return auditInfo;
            }
        }
        
        try {
            // 查询用户的主部门
            String deptSql = """
                SELECT d.id as dept_id
                FROM sys_user u
                LEFT JOIN sys_user_departments ud ON u.id = ud.user_id AND ud.is_primary = true
                LEFT JOIN sys_departments d ON ud.dept_id = d.id
                WHERE u.id = ?
            """;
            
            Map<String, Object> deptResult = null;
            try {
                deptResult = jdbcTemplate.queryForMap(deptSql, userId);
            } catch (Exception e) {
                // 没有主部门
            }
            
            // 如果没有主部门，尝试获取第一个部门
            String deptId = null;
            if (deptResult != null && deptResult.get("dept_id") != null) {
                deptId = String.valueOf(deptResult.get("dept_id"));
            } else {
                String firstDeptSql = """
                    SELECT d.id as dept_id
                    FROM sys_user_departments ud
                    INNER JOIN sys_departments d ON ud.dept_id = d.id
                    WHERE ud.user_id = ?
                    ORDER BY ud.created_at
                    LIMIT 1
                """;
                try {
                    Map<String, Object> firstDept = jdbcTemplate.queryForMap(firstDeptSql, userId);
                    if (firstDept != null && firstDept.get("dept_id") != null) {
                        deptId = String.valueOf(firstDept.get("dept_id"));
                    }
                } catch (Exception e) {
                    // 用户没有部门
                }
            }
            
            // 查询用户的第一个角色
            String roleSql = """
                SELECT r.id as role_id
                FROM sys_user_role ur
                INNER JOIN sys_role r ON ur.role_id = r.id
                WHERE ur.user_id = ?
                ORDER BY ur.created_at
                LIMIT 1
            """;
            
            String roleId = null;
            try {
                Map<String, Object> roleResult = jdbcTemplate.queryForMap(roleSql, userId);
                if (roleResult != null && roleResult.get("role_id") != null) {
                    roleId = String.valueOf(roleResult.get("role_id"));
                }
            } catch (Exception e) {
                // 用户没有角色
            }
            
            // 注意：不要重置schema，因为可能在其他事务中使用
            // 事务会自动处理schema的设置
            
            // 构建返回结果
            Map<String, String> auditInfo = new HashMap<>();
            auditInfo.put("userId", userId);
            auditInfo.put("deptId", deptId);
            auditInfo.put("roleId", roleId);
            
            return auditInfo;
        } catch (Exception e) {
            // 查询失败，返回基本信息
            // 如果事务已中止，不要再执行SQL，直接返回
            if (e.getMessage() != null && e.getMessage().contains("current transaction is aborted")) {
                Map<String, String> auditInfo = new HashMap<>();
                auditInfo.put("userId", userId);
                auditInfo.put("deptId", null);
                auditInfo.put("roleId", null);
                return auditInfo;
            }
            // 其他错误也返回空信息
            Map<String, String> auditInfo = new HashMap<>();
            auditInfo.put("userId", userId);
            auditInfo.put("deptId", null);
            auditInfo.put("roleId", null);
            return auditInfo;
        }
    }
}


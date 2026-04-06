package com.loopflow.tenant.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 租户上下文管理服务
 * 用于在多租户环境中管理当前用户的租户上下文
 */
@Service
public class TenantContextService {

    @Autowired
    private JdbcTemplate platformJdbcTemplate;

    private static final String TENANT_CODE_HEADER = "X-Tenant-Code";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String TENANT_SCHEMA_HEADER = "X-Tenant-Schema";

    /**
     * 从请求头中获取租户代码
     */
    public String getCurrentTenantCode() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            return request.getHeader(TENANT_CODE_HEADER);
        }
        return null;
    }

    /**
     * 从请求头中获取用户ID
     */
    public String getCurrentUserId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            return request.getHeader(USER_ID_HEADER);
        }
        return null;
    }

    /**
     * 从请求头中获取租户Schema名称
     */
    public String getCurrentTenantSchema() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String schemaName = request.getHeader(TENANT_SCHEMA_HEADER);
            if (schemaName != null) {
                return schemaName;
            }
            // 如果没有Schema头，根据租户代码生成
            String tenantCode = getCurrentTenantCode();
            if (tenantCode != null) {
                return "tenant_" + tenantCode.toLowerCase();
            }
        }
        return null;
    }

    /**
     * 验证当前用户是否有权限访问指定租户
     */
    public boolean hasAccessToTenant(String tenantCode) {
        String currentTenantCode = getCurrentTenantCode();
        return tenantCode != null && tenantCode.equals(currentTenantCode);
    }

    /**
     * 获取租户上下文信息
     */
    public Map<String, Object> getTenantContext() {
        return Map.of(
            "tenantCode", getCurrentTenantCode(),
            "userId", getCurrentUserId(),
            "tenantSchema", getCurrentTenantSchema()
        );
    }

    /**
     * 检查租户上下文是否有效
     */
    public boolean isTenantContextValid() {
        String tenantCode = getCurrentTenantCode();
        String userId = getCurrentUserId();
        return tenantCode != null && userId != null;
    }

    /**
     * 根据Token获取用户信息
     */
    public Map<String, Object> getUserInfoByToken(String token) {
        try {
            String sql = """
                SELECT u.id, u.username, u.email, u.phone, u.real_name, 
                       u.tenant_code, u.user_type, u.status, t.schema_name
                FROM platform_users u
                INNER JOIN user_tokens ut ON u.id = ut.user_id
                LEFT JOIN tenants t ON u.tenant_code = t.tenant_code
                WHERE ut.token = ? AND ut.expires_at > NOW() AND ut.deleted = 0
                """;
            
            Map<String, Object> user = platformJdbcTemplate.queryForMap(sql, token);
            
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("userId", user.get("id"));
            userInfo.put("username", user.get("username"));
            userInfo.put("email", user.get("email"));
            userInfo.put("phone", user.get("phone"));
            userInfo.put("realName", user.get("real_name"));
            userInfo.put("tenantCode", user.get("tenant_code"));
            userInfo.put("userType", user.get("user_type"));
            userInfo.put("status", user.get("status"));
            userInfo.put("tenantSchema", user.get("schema_name"));
            
            return userInfo;
        } catch (Exception e) {
            return null;
        }
    }
}

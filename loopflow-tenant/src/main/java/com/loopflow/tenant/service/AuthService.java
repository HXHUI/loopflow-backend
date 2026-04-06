package com.loopflow.tenant.service;

import com.loopflow.tenant.service.PlatformUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 认证服务
 */
@Service
public class AuthService {

    @Autowired
    private PlatformUserService platformUserService;

    @Autowired
    private JdbcTemplate platformJdbcTemplate;

    /**
     * 用户登录（手机号）
     */
    public Map<String, Object> loginByPhone(String phone, String password, Boolean rememberMe) {
        try {
            // 查询用户信息
            String sql = """
                SELECT id, username, password_hash, email, phone, real_name, 
                       tenant_code, user_type, status, created_at
                FROM platform_users 
                WHERE phone = ? AND deleted = 0
                """;
            
            Map<String, Object> user = platformJdbcTemplate.queryForMap(sql, phone);
            
            if (user == null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "手机号或密码错误");
                return response;
            }

            // 验证密码（这里简化处理，实际应该使用BCrypt等加密算法）
            String storedPassword = (String) user.get("password_hash");
            if (!password.equals(storedPassword)) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "手机号或密码错误");
                return response;
            }

            // 检查用户状态
            String status = (String) user.get("status");
            if (!"ACTIVE".equals(status)) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "用户账户已被禁用");
                return response;
            }

            // 生成token
            String token = generateToken();
            
            // 保存token到数据库（简化处理）
            saveToken(token, (String) user.get("id"), rememberMe);

            // 更新最后登录时间
            updateLastLoginTime((String) user.get("id"));

            // 获取租户详细信息
            String tenantCode = (String) user.get("tenant_code");
            Map<String, Object> tenantInfo = getTenantInfo(tenantCode);
            
            // 构建响应
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "登录成功");
            response.put("token", token);
            
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.get("id"));
            userInfo.put("username", user.get("username"));
            userInfo.put("email", user.get("email"));
            userInfo.put("phone", user.get("phone"));
            userInfo.put("realName", user.get("real_name"));
            userInfo.put("tenantCode", tenantCode);
            userInfo.put("userType", user.get("user_type"));
            userInfo.put("status", user.get("status"));
            
            response.put("user", userInfo);
            response.put("tenant", tenantInfo);
            
            return response;

        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "登录失败: " + e.getMessage());
            return response;
        }
    }

    /**
     * 用户登出
     */
    public Map<String, Object> logout(String token) {
        try {
            if (token != null && token.startsWith("Bearer ")) {
                token = token.substring(7);
                // 删除token（简化处理）
                deleteToken(token);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "登出成功");
            return response;

        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "登出失败: " + e.getMessage());
            return response;
        }
    }

    /**
     * 验证token
     */
    public Map<String, Object> verifyToken(String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Token格式错误");
                return response;
            }

            token = token.substring(7);
            
            // 验证token（简化处理）
            String sql = """
                SELECT u.id, u.username, u.email, u.phone, u.real_name, 
                       u.tenant_code, u.user_type, u.status
                FROM platform_users u
                INNER JOIN user_tokens t ON u.id = t.user_id
                WHERE t.token = ? AND t.expires_at > ? AND t.deleted = 0
                """;
            
            Map<String, Object> user = platformJdbcTemplate.queryForMap(sql, token, LocalDateTime.now());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Token验证成功");
            
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.get("id"));
            userInfo.put("username", user.get("username"));
            userInfo.put("email", user.get("email"));
            userInfo.put("phone", user.get("phone"));
            userInfo.put("realName", user.get("real_name"));
            userInfo.put("tenantCode", user.get("tenant_code"));
            userInfo.put("userType", user.get("user_type"));
            userInfo.put("status", user.get("status"));
            
            response.put("user", userInfo);
            return response;

        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Token验证失败: " + e.getMessage());
            return response;
        }
    }

    /**
     * 生成token
     */
    private String generateToken() {
        return "token_" + UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 保存token
     */
    private void saveToken(String token, String userId, Boolean rememberMe) {
        LocalDateTime expiresAt = rememberMe ? 
            LocalDateTime.now().plusDays(30) : 
            LocalDateTime.now().plusDays(1);
            
        String sql = """
            INSERT INTO user_tokens (id, user_id, token, expires_at, created_at, deleted)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        
        String tokenId = UUID.randomUUID().toString().replace("-", "");
        platformJdbcTemplate.update(sql, tokenId, userId, token, expiresAt, LocalDateTime.now(), 0);
    }

    /**
     * 删除token
     */
    private void deleteToken(String token) {
        String sql = "UPDATE user_tokens SET deleted = 1 WHERE token = ?";
        platformJdbcTemplate.update(sql, token);
    }

    /**
     * 更新最后登录时间
     */
    private void updateLastLoginTime(String userId) {
        String sql = "UPDATE platform_users SET last_login_time = ? WHERE id = ?";
        platformJdbcTemplate.update(sql, LocalDateTime.now(), userId);
    }

    /**
     * 获取租户信息
     */
    private Map<String, Object> getTenantInfo(String tenantCode) {
        try {
            String sql = """
                SELECT tenant_name, tenant_code, industry_template, schema_name, status,
                       contact_person, contact_phone, contact_email, address, description,
                       created_at, updated_at
                FROM tenants 
                WHERE tenant_code = ? AND deleted = 0
                """;
            
            Map<String, Object> tenant = platformJdbcTemplate.queryForMap(sql, tenantCode);
            
            Map<String, Object> tenantInfo = new HashMap<>();
            tenantInfo.put("tenantName", tenant.get("tenant_name"));
            tenantInfo.put("tenantCode", tenant.get("tenant_code"));
            tenantInfo.put("industryTemplate", tenant.get("industry_template"));
            tenantInfo.put("schemaName", tenant.get("schema_name"));
            tenantInfo.put("status", tenant.get("status"));
            tenantInfo.put("contactPerson", tenant.get("contact_person"));
            tenantInfo.put("contactPhone", tenant.get("contact_phone"));
            tenantInfo.put("contactEmail", tenant.get("contact_email"));
            tenantInfo.put("address", tenant.get("address"));
            tenantInfo.put("description", tenant.get("description"));
            tenantInfo.put("createdAt", tenant.get("created_at"));
            tenantInfo.put("updatedAt", tenant.get("updated_at"));
            
            return tenantInfo;
        } catch (Exception e) {
            // 如果获取租户信息失败，返回基本信息
            Map<String, Object> tenantInfo = new HashMap<>();
            tenantInfo.put("tenantCode", tenantCode);
            tenantInfo.put("tenantName", "未知租户");
            tenantInfo.put("status", "UNKNOWN");
            return tenantInfo;
        }
    }
}

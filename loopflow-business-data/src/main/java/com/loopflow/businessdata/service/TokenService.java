package com.loopflow.businessdata.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Token服务
 * 用于从token获取用户信息
 */
@Service
public class TokenService {
    
    @Autowired(required = false)
    @Qualifier("platformJdbcTemplate")
    private JdbcTemplate platformJdbcTemplate;
    
    /**
     * 从token获取用户ID
     * 
     * @param token token字符串（不包含Bearer前缀）
     * @return 用户ID，如果token无效或过期则返回null
     */
    public String getUserIdFromToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            System.out.println("TokenService: token为空");
            return null;
        }
        
        String originalToken = token;
        
        // 如果token包含Bearer前缀，移除它
        if (token.startsWith("Bearer ")) {
            token = token.substring(7).trim();
            System.out.println("TokenService: 移除了Bearer前缀，原始=" + originalToken + ", 处理后=" + token);
        }
        
        // 如果没有platformJdbcTemplate，说明不在platform数据库环境中
        if (platformJdbcTemplate == null) {
            System.out.println("TokenService: platformJdbcTemplate未注入");
            return null;
        }
        
        try {
            // 分两步查询，避免JOIN时的排序规则冲突
            // 第一步：从user_tokens表获取user_id
            String tokenSql = """
                SELECT user_id, expires_at
                FROM user_tokens
                WHERE CAST(token AS BINARY) = CAST(? AS BINARY)
                AND expires_at > NOW()
                AND deleted = 0
                LIMIT 1
            """;
            
            System.out.println("TokenService: 准备查询token, token长度=" + token.length() + ", token=" + token);
            System.out.println("TokenService: 当前时间 (Java)=" + LocalDateTime.now());
            
            Map<String, Object> tokenResult = platformJdbcTemplate.queryForMap(tokenSql, token);
            if (tokenResult == null || tokenResult.get("user_id") == null) {
                System.out.println("TokenService: token不存在或已过期");
                return null;
            }
            
            String userId = String.valueOf(tokenResult.get("user_id"));
            System.out.println("TokenService: 从token表获取到user_id=" + userId);
            
            // 第二步：验证用户是否存在且未被删除
            String userSql = """
                SELECT id
                FROM platform_users
                WHERE id = ?
                AND deleted = 0
                LIMIT 1
            """;
            
            Map<String, Object> userResult = platformJdbcTemplate.queryForMap(userSql, userId);
            if (userResult != null && userResult.get("id") != null) {
                System.out.println("TokenService: 查询成功, userId=" + userId);
                return userId;
            }
            System.out.println("TokenService: 用户不存在或已被删除");
        } catch (Exception e) {
            // token无效或过期，返回null
            System.err.println("TokenService: 查询token失败: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        
        return null;
    }
    
    /**
     * 从Authorization header获取用户ID
     * 
     * @param authHeader Authorization header的值（可能包含Bearer前缀）
     * @return 用户ID，如果token无效或过期则返回null
     */
    public String getUserIdFromAuthHeader(String authHeader) {
        if (authHeader == null || authHeader.trim().isEmpty()) {
            System.out.println("TokenService: authHeader为空");
            return null;
        }
        
        if (platformJdbcTemplate == null) {
            System.out.println("TokenService: platformJdbcTemplate 未注入");
            return null;
        }
        
        System.out.println("TokenService: 开始解析token, authHeader长度=" + authHeader.length());
        String userId = getUserIdFromToken(authHeader);
        if (userId != null) {
            System.out.println("TokenService: 成功获取用户ID=" + userId);
        } else {
            System.out.println("TokenService: 未能从token获取用户ID");
        }
        return userId;
    }
}


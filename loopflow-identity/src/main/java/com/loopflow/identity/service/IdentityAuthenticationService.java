package com.loopflow.identity.service;

import com.loopflow.identity.entity.User;
import com.loopflow.identity.entity.Role;
import com.loopflow.identity.entity.Permission;

/**
 * 身份认证服务
 * 实现用户身份认证功能
 */
public interface IdentityAuthenticationService {
    
    /**
     * 用户登录
     */
    String login(String username, String password, String tenantCode);
    
    /**
     * 用户登出
     */
    void logout(String token);
    
    /**
     * 验证token
     */
    boolean validateToken(String token);
    
    /**
     * 刷新token
     */
    String refreshToken(String token);
    
    /**
     * 获取用户信息
     */
    User getUserByToken(String token);
}

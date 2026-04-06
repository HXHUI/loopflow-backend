package com.loopflow.businessdata.util;

import com.loopflow.businessdata.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 用户上下文工具类
 * 统一获取当前用户ID和租户代码的逻辑
 */
@Component
public class UserContextUtil implements ApplicationContextAware {
    
    private static ApplicationContext applicationContext;
    
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String TENANT_CODE_HEADER = "X-Tenant-Code";
    private static final String AUTHORIZATION_HEADER = "Authorization";
    
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        UserContextUtil.applicationContext = applicationContext;
    }
    
    /**
     * 获取TokenService实例
     */
    private static TokenService getTokenService() {
        if (applicationContext != null) {
            try {
                return applicationContext.getBean(TokenService.class);
            } catch (Exception e) {
                // TokenService可能不存在或未配置，返回null
                return null;
            }
        }
        return null;
    }
    
    /**
     * 从请求头获取当前用户ID
     * 优先从Authorization token解析，如果失败则从X-User-Id header获取
     * 
     * @param request HTTP请求对象
     * @return 用户ID，如果未找到则返回null
     */
    public static String getCurrentUserId(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        
        // 优先从Authorization token解析用户ID
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        System.out.println("UserContextUtil: Authorization header=" + (authHeader != null ? (authHeader.length() > 30 ? authHeader.substring(0, 30) + "..." : authHeader) : "null"));
        if (authHeader != null && !authHeader.trim().isEmpty()) {
            TokenService tokenService = getTokenService();
            System.out.println("UserContextUtil: TokenService=" + (tokenService != null ? "已获取" : "未获取到"));
            if (tokenService != null) {
                String userId = tokenService.getUserIdFromAuthHeader(authHeader);
                if (userId != null && !userId.trim().isEmpty()) {
                    System.out.println("UserContextUtil: 成功获取用户ID=" + userId);
                    return userId.trim();
                } else {
                    System.out.println("UserContextUtil: 从token未能获取用户ID");
                }
            } else {
                System.out.println("UserContextUtil: TokenService为null，无法解析token");
            }
        } else {
            System.out.println("UserContextUtil: Authorization header为空");
        }
        
        // 如果token解析失败，尝试从 X-User-Id header获取（作为备用方案）
        String userId = request.getHeader(USER_ID_HEADER);
        if (userId != null && !userId.trim().isEmpty()) {
            return userId.trim();
        }
        
        return null;
    }
    
    /**
     * 从请求头获取当前用户ID（从RequestContextHolder）
     * 
     * @return 用户ID，如果未找到则返回null
     */
    public static String getCurrentUserId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            return getCurrentUserId(attributes.getRequest());
        }
        return null;
    }
    
    /**
     * 从请求头获取租户代码
     * 
     * @param request HTTP请求对象
     * @return 租户代码，如果未找到则返回null
     */
    public static String getTenantCode(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        
        String tenantCode = request.getHeader(TENANT_CODE_HEADER);
        if (tenantCode != null && !tenantCode.trim().isEmpty()) {
            return tenantCode.trim();
        }
        
        return null;
    }
    
    /**
     * 从请求头获取租户代码（从RequestContextHolder）
     * 
     * @return 租户代码，如果未找到则返回null
     */
    public static String getTenantCode() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            return getTenantCode(attributes.getRequest());
        }
        return null;
    }
    
    /**
     * 规范化schema名称
     * 
     * @param tenantCode 租户代码
     * @return 规范化后的schema名称
     */
    public static String normalizeSchemaName(String tenantCode) {
        if (tenantCode == null || tenantCode.trim().isEmpty()) {
            return null;
        }
        
        String normalized = tenantCode.toLowerCase();
        if (normalized.startsWith("tenant_")) {
            return normalized;
        } else {
            return "tenant_" + normalized;
        }
    }
}


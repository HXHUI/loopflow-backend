package com.loopflow.tenant.interceptor;

import com.loopflow.tenant.service.TenantContextService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * 租户上下文拦截器
 * 从Token中解析用户和租户信息，设置到请求头中
 */
@Component
public class TenantContextInterceptor implements HandlerInterceptor {

    @Autowired
    private TenantContextService tenantContextService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 跳过健康检查和认证相关的接口
        String requestURI = request.getRequestURI();
        if (requestURI.contains("/health") || 
            requestURI.contains("/auth/login") || 
            requestURI.contains("/auth/logout") ||
            requestURI.contains("/auth/test")) {
            return true;
        }

        // 从Authorization头中获取Token
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            
            // 从Token中解析用户和租户信息
            Map<String, Object> userInfo = tenantContextService.getUserInfoByToken(token);
            if (userInfo != null) {
                // 设置租户上下文到请求属性
                String tenantCode = (String) userInfo.get("tenantCode");
                String userId = (String) userInfo.get("userId");
                String tenantSchema = (String) userInfo.get("tenantSchema");
                
                if (tenantCode != null) {
                    request.setAttribute("X-Tenant-Code", tenantCode);
                }
                if (userId != null) {
                    request.setAttribute("X-User-Id", userId);
                }
                if (tenantSchema != null) {
                    request.setAttribute("X-Tenant-Schema", tenantSchema);
                }
            }
        }

        return true;
    }
}

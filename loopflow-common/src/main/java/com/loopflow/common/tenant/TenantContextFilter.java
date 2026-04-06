package com.loopflow.common.tenant;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 租户上下文过滤器
 */
@Slf4j
@Component
public class TenantContextFilter extends OncePerRequestFilter {
    
    private static final String TENANT_HEADER = "X-Tenant-ID";
    private static final String DEFAULT_TENANT = "default";
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        
        try {
            // 从请求头获取租户ID
            String tenantId = request.getHeader(TENANT_HEADER);
            
            // 如果没有租户ID，使用默认租户
            if (tenantId == null || tenantId.trim().isEmpty()) {
                tenantId = DEFAULT_TENANT;
            }
            
            // 设置租户上下文
            TenantContext.setTenantId(tenantId);
            
            log.debug("设置租户上下文: {}", tenantId);
            
            // 继续执行过滤器链
            filterChain.doFilter(request, response);
            
        } finally {
            // 清理租户上下文
            TenantContext.clear();
        }
    }
}

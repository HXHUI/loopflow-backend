package com.loopflow.metadata.interceptor;

import com.loopflow.metadata.context.TenantContext;
import com.loopflow.metadata.context.TenantContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 租户拦截器
 * 从请求头或参数中获取租户信息并设置到上下文中
 * 注意：元数据服务不需要查询tenants表，只需要从请求头获取租户代码并生成schema名称
 */
@Component
public class TenantInterceptor implements HandlerInterceptor {
    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;
    
    /**
     * 规范化schema名称，确保只包含一个tenant前缀
     */
    private String normalizeSchemaName(String tenantCode) {
        if (tenantCode == null || tenantCode.isEmpty()) {
            return null;
        }
        String normalized = tenantCode.toLowerCase();
        return normalized.startsWith("tenant_") ? normalized : ("tenant_" + normalized);
    }
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 从请求头获取租户信息
        String tenantCode = request.getHeader("X-Tenant-Code");
        
        // 如果请求头没有，尝试从参数获取
        if (tenantCode == null || tenantCode.isEmpty()) {
            tenantCode = request.getParameter("tenantCode");
        }
        
        // 如果没有租户代码，不设置上下文（让调用方处理）
        if (tenantCode == null || tenantCode.isEmpty()) {
            return true;
        }
        
        // 生成schema名称
        String schemaName = normalizeSchemaName(tenantCode);
        
        // 创建租户上下文（不需要查询数据库）
        TenantContext tenantContext = new TenantContext();
        tenantContext.setTenantCode(tenantCode);
        tenantContext.setSchemaName(schemaName);
        // 其他字段设为null，因为元数据服务不需要这些信息
        
        // 设置到当前线程上下文
        TenantContextHolder.setTenantContext(tenantContext);
        
        // 设置本次连接的 search_path，便于后续 MyBatis/JPA 直接访问表
        if (jdbcTemplate != null && schemaName != null) {
            try {
                jdbcTemplate.execute("SET search_path TO \"" + schemaName + "\" , public");
            } catch (Exception ignore) {}
        }
        
        return true;
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 请求完成后清除租户上下文
        TenantContextHolder.clear();
    }
}

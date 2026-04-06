package com.loopflow.metadata.context;

/**
 * 租户上下文持有者
 * 使用ThreadLocal存储当前线程的租户信息
 */
public class TenantContextHolder {
    
    private static final ThreadLocal<TenantContext> TENANT_CONTEXT = new ThreadLocal<>();
    
    /**
     * 设置当前租户上下文
     */
    public static void setTenantContext(TenantContext tenantContext) {
        TENANT_CONTEXT.set(tenantContext);
    }
    
    /**
     * 获取当前租户上下文
     */
    public static TenantContext getTenantContext() {
        return TENANT_CONTEXT.get();
    }
    
    /**
     * 获取当前租户ID
     */
    public static String getCurrentTenantId() {
        TenantContext context = getTenantContext();
        return context != null ? context.getTenantId() : null;
    }
    
    /**
     * 获取当前租户代码
     */
    public static String getCurrentTenantCode() {
        TenantContext context = getTenantContext();
        return context != null ? context.getTenantCode() : null;
    }
    
    /**
     * 获取当前Schema名称
     */
    public static String getCurrentSchemaName() {
        TenantContext context = getTenantContext();
        return context != null ? context.getSchemaName() : null;
    }
    
    /**
     * 清除当前租户上下文
     */
    public static void clear() {
        TENANT_CONTEXT.remove();
    }
    
    /**
     * 检查是否有租户上下文
     */
    public static boolean hasTenantContext() {
        return getTenantContext() != null;
    }
}

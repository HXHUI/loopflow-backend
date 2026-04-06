package com.loopflow.businessdata.context;

/**
 * 租户上下文持有者（ThreadLocal）
 */
public class TenantContextHolder {
    private static final ThreadLocal<TenantContext> CONTEXT = new ThreadLocal<>();
    
    public static void setTenantContext(TenantContext context) {
        CONTEXT.set(context);
    }
    
    public static TenantContext getTenantContext() {
        return CONTEXT.get();
    }
    
    public static String getCurrentSchemaName() {
        TenantContext context = CONTEXT.get();
        return context != null ? context.getSchemaName() : null;
    }
    
    public static void clear() {
        CONTEXT.remove();
    }
}


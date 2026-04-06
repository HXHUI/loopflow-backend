package com.loopflow.common.tenant;

import lombok.extern.slf4j.Slf4j;

/**
 * 租户上下文
 */
@Slf4j
public class TenantContext {
    
    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();
    
    /**
     * 设置租户ID
     */
    public static void setTenantId(String tenantId) {
        TENANT_ID.set(tenantId);
        log.debug("设置租户ID: {}", tenantId);
    }
    
    /**
     * 获取租户ID
     */
    public static String getTenantId() {
        String tenantId = TENANT_ID.get();
        if (tenantId == null) {
            log.warn("租户ID为空，使用默认租户");
            return "default";
        }
        return tenantId;
    }
    
    /**
     * 清除租户上下文
     */
    public static void clear() {
        String tenantId = TENANT_ID.get();
        TENANT_ID.remove();
        log.debug("清除租户上下文: {}", tenantId);
    }
    
    /**
     * 检查是否有租户上下文
     */
    public static boolean hasTenant() {
        return TENANT_ID.get() != null;
    }
}

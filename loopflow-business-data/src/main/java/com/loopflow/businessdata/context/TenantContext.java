package com.loopflow.businessdata.context;

import lombok.Data;

/**
 * 租户上下文
 */
@Data
public class TenantContext {
    private String tenantCode;
    private String schemaName;
}


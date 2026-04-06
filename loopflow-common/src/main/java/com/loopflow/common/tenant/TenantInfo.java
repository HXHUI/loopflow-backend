package com.loopflow.common.tenant;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 租户信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantInfo implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 租户ID
     */
    private String tenantId;
    
    /**
     * 租户名称
     */
    private String tenantName;
    
    /**
     * 租户代码
     */
    private String tenantCode;
    
    /**
     * 行业模板
     */
    private String industryTemplate;
    
    /**
     * 租户状态
     */
    private String status;
    
    /**
     * 租户配置
     */
    private String config;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

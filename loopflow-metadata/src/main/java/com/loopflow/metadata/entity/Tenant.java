package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 租户实体 - 匹配新架构
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tenants")
public class Tenant {
    
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    
    /**
     * 租户名称
     */
    private String tenantName;
    
    /**
     * 租户编码
     */
    private String tenantCode;
    
    /**
     * 行业模板
     */
    private String industryTemplate;
    
    /**
     * Schema名称
     */
    private String schemaName;
    
    /**
     * 状态
     */
    private String status;
    
    /**
     * 联系人
     */
    private String contactPerson;
    
    /**
     * 联系电话
     */
    private String contactPhone;
    
    /**
     * 联系邮箱
     */
    private String contactEmail;
    
    /**
     * 地址
     */
    private String address;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    
    /**
     * 创建人
     */
    private String createdBy;
    
    /**
     * 更新人
     */
    private String updatedBy;
    
    public Tenant() {}
    
    public Tenant(String id, String tenantName, String tenantCode) {
        this.id = id;
        this.tenantName = tenantName;
        this.tenantCode = tenantCode;
        this.status = "ACTIVE";
    }
}

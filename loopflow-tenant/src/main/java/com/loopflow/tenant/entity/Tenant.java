package com.loopflow.tenant.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 租户实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tenants")
public class Tenant {
    
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    
    @TableField("tenant_name")
    private String tenantName;
    
    @TableField("tenant_code")
    private String tenantCode;
    
    @TableField("industry_template")
    private String industryTemplate;
    
    @TableField("schema_name")
    private String schemaName;
    
    @TableField("status")
    private String status; // ACTIVE, SUSPENDED, TRIAL
    
    @TableField("contact_person")
    private String contactPerson;
    
    @TableField("contact_phone")
    private String contactPhone;
    
    @TableField("contact_email")
    private String contactEmail;
    
    @TableField("address")
    private String address;
    
    @TableField("description")
    private String description;
    
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;
    
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;
    
    @TableLogic
    @TableField("deleted")
    private Integer deleted; // 0 for not deleted, 1 for deleted
}

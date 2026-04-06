package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 表单字段配置实体 - 租户业务数据库版本
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("form_field_configs")
public class FormFieldConfig {
    
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 表单ID
     */
    private String formId;
    
    /**
     * 属性ID
     */
    private String attributeId;
    
    /**
     * 字段顺序
     */
    private Integer fieldOrder;
    
    /**
     * 是否可见
     */
    private Boolean isVisible;
    
    /**
     * 是否只读
     */
    private Boolean isReadonly;
    
    /**
     * UI配置（JSONB格式）
     */
    private String uiConfig;
    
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
}

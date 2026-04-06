package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 属性定义实体 - 租户业务数据库版本
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("attribute_definitions")
public class AttributeDefinition {
    
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 对象ID
     */
    private String objectId;
    
    /**
     * 属性名称
     */
    private String attributeName;
    
    /**
     * 显示名称
     */
    private String displayName;
    
    /**
     * 数据类型
     */
    private String dataType;
    
    /**
     * 是否必填
     */
    private Boolean isRequired;
    
    /**
     * 是否唯一
     */
    private Boolean isUnique;
    
    /**
     * 默认值
     */
    private String defaultValue;
    
    /**
     * 验证规则（JSONB格式）
     */
    private String validationRules;
    
    /**
     * 显示顺序
     */
    private Integer displayOrder;
    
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

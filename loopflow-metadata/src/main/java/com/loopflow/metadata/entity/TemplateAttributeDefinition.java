package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 模板属性定义实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("template_attribute_definition")
public class TemplateAttributeDefinition {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    /**
     * 对象定义ID
     */
    private Long objectDefinitionId;
    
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
     * 验证规则（JSON格式）
     */
    private String validationRules;
    
    /**
     * UI配置（JSON格式）
     */
    private String uiConfig;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

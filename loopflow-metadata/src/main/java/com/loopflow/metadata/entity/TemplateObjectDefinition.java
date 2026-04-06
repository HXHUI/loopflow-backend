package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 模板对象定义实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("template_object_definition")
public class TemplateObjectDefinition {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    /**
     * 模板ID
     */
    private String templateId;
    
    /**
     * 对象名称
     */
    private String objectName;
    
    /**
     * 显示名称
     */
    private String displayName;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 表名
     */
    private String tableName;
    
    /**
     * 是否核心对象
     */
    private Boolean isCore;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

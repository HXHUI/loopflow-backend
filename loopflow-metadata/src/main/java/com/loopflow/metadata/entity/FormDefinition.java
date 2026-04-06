package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 表单定义实体 - 租户业务数据库版本
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("form_definitions")
public class FormDefinition {
    
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 对象ID
     */
    private String objectId;
    
    /**
     * 表单名称
     */
    private String formName;
    
    /**
     * 显示名称
     */
    private String displayName;
    
    /**
     * 表单类型（CREATE, EDIT, VIEW）
     */
    private String formType;
    
    /**
     * 布局配置（JSONB格式）
     */
    private String layoutConfig;
    
    /**
     * 状态
     */
    private String status;
    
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

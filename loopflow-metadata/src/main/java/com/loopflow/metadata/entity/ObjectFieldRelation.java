package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 对象-字段关系实体
 */
@Data
@TableName("object_field_relations")
public class ObjectFieldRelation {
    
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;
    
    /**
     * 对象ID
     */
    private String objectId;
    
    /**
     * 字段ID（关联到 field_definitions 表）
     */
    private String fieldId;
    
    /**
     * 是否必填
     */
    private Boolean isRequired;
    
    /**
     * 显示顺序
     */
    private Integer displayOrder;
    
    /**
     * 字段选项（JSONB）
     */
    private String fieldOptions;
}


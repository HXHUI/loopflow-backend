package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 对象定义实体 - 三层架构版本（租户业务数据库Schema）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("object_definitions")
public class ObjectDefinition {
    
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 对象编码
     */
    private String code;
    
    /**
     * 对象名称
     */
    private String name;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 分类
     */
    private String category;
    
    /**
     * 对象类别（MASTER/TRANSACTION/REFERENCE等）
     */
    private String objectCategory;
    
    /**
     * 扩展选项（JSONB）
     */
    private String options;
    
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
    
    public ObjectDefinition() {}
    
    public ObjectDefinition(String code, String name) {
        this.code = code;
        this.name = name;
        this.status = "ACTIVE";
    }
}

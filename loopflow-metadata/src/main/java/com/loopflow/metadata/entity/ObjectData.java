package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 对象数据实体 - 租户业务数据库版本
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("object_data")
public class ObjectData {
    
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 对象名称
     */
    private String objectName;
    
    /**
     * 数据（JSONB格式）
     */
    private String data;
    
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

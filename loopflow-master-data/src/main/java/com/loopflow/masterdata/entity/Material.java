package com.loopflow.masterdata.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 物料实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("materials")
public class Material {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    private String materialCode;
    
    private String materialName;
    
    private String category;
    
    private String unit;
    
    private String description;
    
    private String status;
    
    private Long tenantId;
    
    private LocalDateTime createdAt;
    
    private LocalDateTime updatedAt;
    
    private String createdBy;
    
    private String updatedBy;
}

package com.loopflow.masterdata.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 产品实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("products")
public class Product {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    private String productCode;
    
    private String productName;
    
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

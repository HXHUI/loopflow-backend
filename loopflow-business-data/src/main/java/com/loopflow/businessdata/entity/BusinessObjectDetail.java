package com.loopflow.businessdata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 业务对象明细表
 */
@Data
@TableName("business_object_details")
public class BusinessObjectDetail {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    
    private String recordId;  // 对应 business_objects.id
    
    private String partitionId;  // 明细分区ID
    
    private Integer rowIndex;  // 行索引
    
    private Object data;  // JSONB
}


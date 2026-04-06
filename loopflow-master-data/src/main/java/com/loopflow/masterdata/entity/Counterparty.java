package com.loopflow.masterdata.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 交易对手实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("counterparties")
public class Counterparty {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    private String counterpartyCode;
    
    private String counterpartyName;
    
    private String type; // CUSTOMER, SUPPLIER, PARTNER
    
    private String contactPerson;
    
    private String contactPhone;
    
    private String contactEmail;
    
    private String address;
    
    private String description;
    
    private String status;
    
    private Long tenantId;
    
    private LocalDateTime createdAt;
    
    private LocalDateTime updatedAt;
    
    private String createdBy;
    
    private String updatedBy;
}

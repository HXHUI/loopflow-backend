package com.loopflow.businessdata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 业务对象主表
 */
@Data
@TableName("business_objects")
public class BusinessObject {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    
    private String objectCode;
    
    private String documentNo;  // 单据号
    
    private Object data;  // JSONB
    
    private Object variables;  // JSONB，流程变量快照
    
    // 审计字段（只保存ID）
    private String operatorId;  // 经办人ID（可为NULL，如果与创建者相同则复用createdBy）
    
    private String operatorDeptId;  // 经办部门ID
    
    private String operatorRoleId;  // 经办角色ID
    
    private String createdBy;  // 创建者ID
    
    private String updatedBy;  // 修改者ID
    
    private LocalDateTime createdAt;
    
    private LocalDateTime updatedAt;
}


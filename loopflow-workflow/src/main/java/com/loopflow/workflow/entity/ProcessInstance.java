package com.loopflow.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.loopflow.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 流程实例实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("process_instance")
public class ProcessInstance extends BaseEntity {
    
    /**
     * 流程定义ID
     */
    @TableField("process_definition_id")
    private Long processDefinitionId;
    
    /**
     * 流程Key
     */
    @TableField("process_key")
    private String processKey;
    
    /**
     * 业务Key
     */
    @TableField("business_key")
    private String businessKey;
    
    /**
     * 状态
     */
    @TableField("status")
    private String status;
    
    /**
     * 流程变量
     */
    @TableField("variables")
    private String variables;
    
    /**
     * 开始时间
     */
    @TableField("start_time")
    private LocalDateTime startTime;
    
    /**
     * 结束时间
     */
    @TableField("end_time")
    private LocalDateTime endTime;
}

package com.loopflow.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.loopflow.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 流程定义实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("process_definition")
public class ProcessDefinition extends BaseEntity {
    
    /**
     * 流程Key
     */
    @TableField("process_key")
    private String processKey;
    
    /**
     * 流程名称
     */
    @TableField("process_name")
    private String processName;
    
    /**
     * 版本号
     */
    @TableField("version")
    private Integer version;
    
    /**
     * 流程定义JSON
     */
    @TableField("definition_json")
    private String definitionJson;
    
    /**
     * 状态
     */
    @TableField("status")
    private String status;
}

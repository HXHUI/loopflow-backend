package com.loopflow.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.loopflow.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 流程任务实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("process_task")
public class ProcessTask extends BaseEntity {
    
    /**
     * 流程实例ID
     */
    @TableField("process_instance_id")
    private Long processInstanceId;
    
    /**
     * 任务Key
     */
    @TableField("task_key")
    private String taskKey;
    
    /**
     * 任务名称
     */
    @TableField("task_name")
    private String taskName;
    
    /**
     * 指派人
     */
    @TableField("assignee")
    private String assignee;
    
    /**
     * 候选组
     */
    @TableField("candidate_groups")
    private String candidateGroups;
    
    /**
     * 状态
     */
    @TableField("status")
    private String status;
    
    /**
     * 表单数据
     */
    @TableField("form_data")
    private String formData;
    
    /**
     * 完成时间
     */
    @TableField("completed_at")
    private LocalDateTime completedAt;
    
    /**
     * 审批模式: ANY(或签), ALL(会签), PERCENT(按比例), SUPERVISOR_CHAIN(逐级)
     */
    @TableField("approval_mode")
    private String approvalMode;
    
    /**
     * 审批阈值百分比（当模式为PERCENT时使用）
     */
    @TableField("approval_threshold_percent")
    private Integer approvalThresholdPercent;
    
    /**
     * 层级深度（当模式为SUPERVISOR_CHAIN时使用，0表示不限制）
     */
    @TableField("hierarchy_depth")
    private Integer hierarchyDepth;
    
    /**
     * 候选人规则配置（JSON格式）
     * 格式：{"type":"ROLE|ORG|POSITION|FIELD|SUPERIOR|SCRIPT|STATIC", ...}
     */
    @TableField("candidate_rule")
    private String candidateRule;
    
    /**
     * SLA配置（JSON格式）
     * 格式：{"enabled":true,"durationHours":24,"durationMinutes":0,"reminders":[...],"onTimeout":"AUTO_PASS|AUTO_REJECT|ESCALATE|NOTIFY_ONLY"}
     */
    @TableField("sla_policy")
    private String slaPolicy;
    
    /**
     * 到期时间
     */
    @TableField("due_at")
    private LocalDateTime dueAt;
    
    /**
     * SLA状态：PENDING, REMINDED, EXPIRED, COMPLETED
     */
    @TableField("sla_status")
    private String slaStatus;
}

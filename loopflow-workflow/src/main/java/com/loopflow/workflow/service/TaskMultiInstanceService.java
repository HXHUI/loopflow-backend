package com.loopflow.workflow.service;
import com.loopflow.workflow.entity.ProcessTask;
import com.loopflow.workflow.mapper.ProcessTaskMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 多实例任务服务
 * 处理会签/或签/按比例/逐级审批的聚合逻辑
 */
@Service
public class TaskMultiInstanceService {

    private final TaskService taskService;
    private final RuntimeService runtimeService;
    private final ProcessTaskMapper processTaskMapper;
    private final AssigneeResolverService assigneeResolverService;

    public TaskMultiInstanceService(
            TaskService taskService,
            RuntimeService runtimeService,
            ProcessTaskMapper processTaskMapper,
            AssigneeResolverService assigneeResolverService) {
        this.taskService = taskService;
        this.runtimeService = runtimeService;
        this.processTaskMapper = processTaskMapper;
        this.assigneeResolverService = assigneeResolverService;
    }

    /**
     * 处理任务完成后的多实例聚合逻辑
     *
     * @param flowableTaskId Flowable任务ID
     * @param approvalResult 审批结果（通过/拒绝）
     */
    @Transactional
    public void handleTaskCompletion(String flowableTaskId, boolean approvalResult) {
        Task task = taskService.createTaskQuery().taskId(flowableTaskId).singleResult();
        if (task == null) {
            return;
        }

        // 尝试从流程变量获取审批模式（优先）
        Map<String, Object> processVars = runtimeService.getVariables(task.getProcessInstanceId());
        String approvalMode = (String) processVars.get("approvalMode_" + task.getTaskDefinitionKey());
        
        // 如果流程变量中没有，尝试从 ProcessTask 表查询
        ProcessTask processTask = null;
        if (approvalMode == null) {
            try {
                LambdaQueryWrapper<ProcessTask> qw = new LambdaQueryWrapper<>();
                qw.eq(ProcessTask::getTaskKey, task.getTaskDefinitionKey());
                try {
                    // 如果表结构中实例ID是Long，则尝试转换；否则忽略该条件
                    Long piId = Long.parseLong(task.getProcessInstanceId());
                    qw.eq(ProcessTask::getProcessInstanceId, piId);
                } catch (NumberFormatException ignore) {
                    // 跳过该条件
                }
                qw.last("LIMIT 1");
                processTask = processTaskMapper.selectOne(qw);
                if (processTask != null) {
                    approvalMode = processTask.getApprovalMode();
                }
            } catch (Exception e) {
                // Mapper可能不存在或数据库连接问题，忽略
            }
        }

        if (approvalMode == null) {
            // 默认按或签处理
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", approvalResult);
            taskService.complete(flowableTaskId, vars);
            return;
        }
        
        if (processTask == null) {
            // 从流程变量中获取其他配置
            processTask = new ProcessTask();
            processTask.setApprovalMode(approvalMode);
            processTask.setApprovalThresholdPercent((Integer) processVars.get("approvalThresholdPercent_" + task.getTaskDefinitionKey()));
            processTask.setHierarchyDepth((Integer) processVars.get("hierarchyDepth_" + task.getTaskDefinitionKey()));
            processTask.setCandidateRule((String) processVars.get("candidateRule_" + task.getTaskDefinitionKey()));
        }
        if (approvalMode == null || "ANY".equals(approvalMode)) {
            // 或签：任一通过即可
            handleOrSign(task, processTask, approvalResult);
        } else if ("ALL".equals(approvalMode)) {
            // 会签：全部通过
            handleCountersign(task, processTask, approvalResult);
        } else if ("PERCENT".equals(approvalMode)) {
            // 按比例
            handlePercentMode(task, processTask, approvalResult);
        } else if ("SUPERVISOR_CHAIN".equals(approvalMode)) {
            // 逐级审批
            handleSupervisorChain(task, processTask, approvalResult);
        } else {
            // 默认按或签处理
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", approvalResult);
            taskService.complete(flowableTaskId, vars);
        }
    }

    /**
     * 处理或签（任一通过即可）
     */
    private void handleOrSign(Task task, ProcessTask processTask, boolean approvalResult) {
        if (approvalResult) {
            // 通过：直接完成流程或跳转到下一节点
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", true);
            vars.put("approvalResult", "approved");
            taskService.complete(task.getId(), vars);
        } else {
            // 拒绝：检查是否所有任务都拒绝，如果是则流程结束
            // 这里简化处理：单个拒绝也继续流程，实际可根据业务需求调整
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", false);
            taskService.complete(task.getId(), vars);
        }
    }

    /**
     * 处理会签（全部通过）
     */
    private void handleCountersign(Task task, ProcessTask processTask, boolean approvalResult) {
        // 获取同一节点的所有任务
        List<Task> allTasks = taskService.createTaskQuery()
                .processInstanceId(task.getProcessInstanceId())
                .taskDefinitionKey(task.getTaskDefinitionKey())
                .list();

        // 统计已完成和待处理的任务
        long totalCount = allTasks.size();
        // 简化：假设Flowable的multi-instance会自动处理聚合
        // 这里主要更新我们的 ProcessTask 记录状态

        Map<String, Object> vars = new HashMap<>();
        vars.put("approved", approvalResult);
        // 如果是最后一个任务，设置聚合结果
        if (totalCount == 1) {
            vars.put("allApproved", approvalResult);
        }
        taskService.complete(task.getId(), vars);
    }

    /**
     * 处理按比例模式
     */
    private void handlePercentMode(Task task, ProcessTask processTask, boolean approvalResult) {
        Integer threshold = processTask.getApprovalThresholdPercent();
        if (threshold == null || threshold <= 0) {
            threshold = 50; // 默认50%
        }

        // 获取同一节点的所有任务（包括已完成的）
        List<Task> activeTasks = taskService.createTaskQuery()
                .processInstanceId(task.getProcessInstanceId())
                .taskDefinitionKey(task.getTaskDefinitionKey())
                .active()
                .list();

        // TODO: 需要从历史任务中统计已完成的审批结果
        // 这里简化处理，实际需要查询历史任务表
        // long approvedCount = ...;
        // long totalCount = ...;
        // double approvalRate = (double) approvedCount / totalCount * 100;

        Map<String, Object> vars = new HashMap<>();
        vars.put("approved", approvalResult);
        taskService.complete(task.getId(), vars);
    }

    /**
     * 处理逐级审批
     */
    private void handleSupervisorChain(Task task, ProcessTask processTask, boolean approvalResult) {
        if (!approvalResult) {
            // 拒绝：流程结束
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", false);
            vars.put("approvalResult", "rejected");
            taskService.complete(task.getId(), vars);
            return;
        }

        // 通过：创建下一级审批任务
        Integer depth = processTask.getHierarchyDepth();
        Map<String, Object> variables = runtimeService.getVariables(task.getProcessInstanceId());

        // 获取发起人
        String initiator = (String) variables.get("initiator");
        if (initiator == null) {
            // 如果没有发起人，完成当前任务
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", true);
            taskService.complete(task.getId(), vars);
            return;
        }

        // 解析候选人规则
        String candidateRuleJson = processTask.getCandidateRule();
        Map<String, Object> context = new HashMap<>(variables);
        context.put("initiator", initiator);
        context.put("currentLevel", getCurrentLevel(variables)); // 当前层级

        List<String> nextLevelAssignees = assigneeResolverService.resolve(candidateRuleJson, context);
        if (nextLevelAssignees.isEmpty()) {
            // 没有找到上级，流程通过
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", true);
            vars.put("approvalResult", "approved");
            taskService.complete(task.getId(), vars);
            return;
        }

        // 完成当前任务，创建下一级任务
        Map<String, Object> vars = new HashMap<>();
        vars.put("approved", true);
        vars.put("nextLevelAssignees", nextLevelAssignees);
        taskService.complete(task.getId(), vars);

        // TODO: 创建下一级审批任务的逻辑
        // 这需要在流程定义中配置多实例，或者通过脚本任务自动创建
    }

    private int getCurrentLevel(Map<String, Object> variables) {
        Object level = variables.get("approvalLevel");
        return level instanceof Number ? ((Number) level).intValue() : 0;
    }
}


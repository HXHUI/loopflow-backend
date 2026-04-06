package com.loopflow.common.core;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {
    
    SUCCESS(200, "操作成功"),
    ERROR(500, "操作失败"),
    
    // 参数错误
    PARAM_ERROR(400, "参数错误"),
    PARAM_MISSING(400, "缺少必要参数"),
    PARAM_INVALID(400, "参数无效"),
    
    // 认证授权
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "禁止访问"),
    TOKEN_EXPIRED(401, "Token已过期"),
    TOKEN_INVALID(401, "Token无效"),
    
    // 业务错误
    BUSINESS_ERROR(400, "业务处理失败"),
    DATA_NOT_FOUND(404, "数据不存在"),
    DATA_ALREADY_EXISTS(409, "数据已存在"),
    OPERATION_NOT_ALLOWED(403, "操作不被允许"),
    
    // 系统错误
    SYSTEM_ERROR(500, "系统内部错误"),
    SERVICE_UNAVAILABLE(503, "服务不可用"),
    DATABASE_ERROR(500, "数据库操作失败"),
    NETWORK_ERROR(500, "网络异常"),
    
    // 租户相关
    TENANT_NOT_FOUND(404, "租户不存在"),
    TENANT_DISABLED(403, "租户已禁用"),
    TENANT_CONFIG_ERROR(400, "租户配置错误"),
    
    // 元数据相关
    OBJECT_NOT_FOUND(404, "对象不存在"),
    ATTRIBUTE_NOT_FOUND(404, "属性不存在"),
    METADATA_ERROR(400, "元数据错误"),
    
    // 流程相关
    PROCESS_NOT_FOUND(404, "流程不存在"),
    PROCESS_INSTANCE_NOT_FOUND(404, "流程实例不存在"),
    TASK_NOT_FOUND(404, "任务不存在"),
    PROCESS_ERROR(400, "流程处理错误"),
    
    // 规则相关
    RULE_NOT_FOUND(404, "规则不存在"),
    RULE_EXECUTION_ERROR(400, "规则执行错误"),
    RULE_CONFIG_ERROR(400, "规则配置错误");
    
    private final Integer code;
    private final String message;
}

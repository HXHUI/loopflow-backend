package com.loopflow.workflow.controller;

import com.loopflow.workflow.init.TenantSchemaInitializer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/workflow")
public class TenantsController {

    private final TenantSchemaInitializer initializer;

    public TenantsController(TenantSchemaInitializer initializer) {
        this.initializer = initializer;
    }

    /**
     * 为指定租户创建Flowable表（若不存在）。
     */
    @PostMapping("/tenants/{tenant}/init-schema")
    public ResponseEntity<?> initSchema(@PathVariable("tenant") String tenant) {
        String schema = tenant == null ? null : tenant.toLowerCase();
        initializer.initializeFlowableSchema(schema);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /**
     * 兼容方式：通过请求头 X-Tenant-Code 指定租户，初始化 Flowable 表。
     * 用法与 business-data 的 schema/init 一致，便于在租户创建流程中统一调用。
     */
    @PostMapping("/schema/init")
    public ResponseEntity<?> initSchemaByHeader(@RequestHeader("X-Tenant-Code") String tenantCode) {
        String schema = tenantCode == null ? null : tenantCode.toLowerCase();
        if (schema == null || schema.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "X-Tenant-Code 不能为空"
            ));
        }
        // 不再强制添加前缀，按传入的 schema 原样使用（仅统一小写）
        initializer.initializeFlowableSchema(schema);
        return ResponseEntity.ok(Map.of("success", true, "schema", schema));
    }
}



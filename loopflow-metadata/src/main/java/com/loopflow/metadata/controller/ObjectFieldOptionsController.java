package com.loopflow.metadata.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/metadata/objects/{objectId}/fields/{fieldId}/options")
public class ObjectFieldOptionsController {

    private final JdbcTemplate jdbcTemplate;

    public ObjectFieldOptionsController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private void setSearchPath(String tenantCode) {
        if (tenantCode == null || tenantCode.isEmpty()) return;
        try { jdbcTemplate.execute("SET search_path TO " + tenantCode + ", public"); } catch (Exception ignored) {}
    }

    @PutMapping
    public ResponseEntity<?> saveOptions(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @PathVariable("fieldId") String fieldId,
            @RequestBody Map<String, Object> body
    ) {
        setSearchPath(tenantCode);
        String sql = "UPDATE object_field_relations SET field_options = to_jsonb(?) WHERE object_id = ? AND field_id = ?";
        // 直接序列化为 JSON 字符串由 PG 接收；部分驱动也支持对象 -> jsonb，简单起见转字符串
        String json = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().valueToTree(body).toString();
        jdbcTemplate.update(sql, json, objectId, fieldId);
        return ResponseEntity.ok(Map.of("success", true));
    }
}



package com.loopflow.metadata.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ObjectWorkflowService {

    private final JdbcTemplate jdbcTemplate;

    public ObjectWorkflowService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void setSearchPath(String tenantCode) {
        if (tenantCode == null || tenantCode.isEmpty()) return;
        try { jdbcTemplate.execute("SET search_path TO " + tenantCode + ", public"); } catch (Exception ignored) {}
    }

    public Map<String, Object> getBinding(String objectId) {
        // 优先使用 workflow_definition_key 列，如果没有则从 options JSONB 中读取（兼容旧数据）
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT workflow_definition_key, workflow_enabled FROM object_definitions WHERE id = ?",
                    objectId
            );
            if (!rows.isEmpty()) {
                Map<String, Object> row = rows.get(0);
                String definitionKey = (String) row.get("workflow_definition_key");
                Object enabledObj = row.get("workflow_enabled");
                Boolean enabled = enabledObj != null && (enabledObj instanceof Boolean ? (Boolean) enabledObj :
                        (enabledObj instanceof Number && ((Number) enabledObj).intValue() != 0));
                Map<String, Object> result = new HashMap<>();
                result.put("definitionKey", definitionKey != null ? definitionKey : "");
                result.put("enabled", enabled != null ? enabled : false);
                return result;
            }
        } catch (Exception e) {
            // 如果列不存在，fallback 到 JSONB 方式
        }
        
        // 兼容旧数据：从 options JSONB 中读取
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT options -> 'workflow' ->> 'definitionKey' AS definitionKey FROM object_definitions WHERE id = ?",
                objectId
        );
        String key = rows.isEmpty() ? null : (String) rows.get(0).get("definitionkey");
        Map<String, Object> result = new HashMap<>();
        result.put("definitionKey", key != null ? key : "");
        result.put("enabled", false);
        return result;
    }

    public void bind(String objectId, String definitionKey) {
        // 优先使用 workflow_definition_key 列
        try {
            String sql = "UPDATE object_definitions SET workflow_definition_key = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            jdbcTemplate.update(sql, definitionKey, objectId);
        } catch (Exception e) {
            // 如果列不存在，fallback 到 JSONB 方式
            String sql = "UPDATE object_definitions SET options = jsonb_set( COALESCE(options,'{}'::jsonb), '{workflow,definitionKey}', to_jsonb(?::text), true ) WHERE id = ?";
            jdbcTemplate.update(sql, definitionKey, objectId);
        }
    }

    public void setEnabled(String objectId, Boolean enabled) {
        // 检查是否已绑定流程定义
        try {
            // 优先检查 workflow_definition_key 列
            String checkSql = "SELECT workflow_definition_key FROM object_definitions WHERE id = ?";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(checkSql, objectId);
            String definitionKey = null;
            
            if (!rows.isEmpty()) {
                definitionKey = (String) rows.get(0).get("workflow_definition_key");
            }
            
            // 如果新列没有，检查旧的 JSONB 存储方式
            if (definitionKey == null || definitionKey.trim().isEmpty()) {
                try {
                    List<Map<String, Object>> jsonbRows = jdbcTemplate.queryForList(
                            "SELECT options -> 'workflow' ->> 'definitionKey' AS definitionKey FROM object_definitions WHERE id = ?",
                            objectId
                    );
                    if (!jsonbRows.isEmpty()) {
                        definitionKey = (String) jsonbRows.get(0).get("definitionkey");
                    }
                } catch (Exception ignored) {
                    // 忽略查询错误
                }
            }
            
            if (definitionKey == null || definitionKey.trim().isEmpty()) {
                throw new RuntimeException("请先绑定流程定义");
            }
            
            // 更新 workflow_enabled
            String updateSql = "UPDATE object_definitions SET workflow_enabled = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            jdbcTemplate.update(updateSql, enabled, objectId);
        } catch (RuntimeException e) {
            if (e.getMessage() != null && e.getMessage().contains("请先绑定流程定义")) {
                throw e;
            }
            // 如果是列不存在的错误，尝试使用 JSONB 方式（如果列不存在，更新会失败）
            try {
                // 检查 workflow_enabled 列是否存在，如果不存在会抛出异常
                jdbcTemplate.queryForList("SELECT workflow_enabled FROM object_definitions WHERE id = ? LIMIT 1", objectId);
                // 如果查询成功但更新失败，重新抛出原始异常
                throw new RuntimeException("更新 workflow_enabled 失败: " + e.getMessage(), e);
            } catch (Exception checkEx) {
                throw new RuntimeException("workflow_enabled 列不存在，请确保表结构已更新");
            }
        } catch (Exception e) {
            throw new RuntimeException("设置审批流状态失败: " + e.getMessage(), e);
        }
    }
}



package com.loopflow.metadata.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FormVariableAdapterService {

    private final JdbcTemplate jdbcTemplate;

    public FormVariableAdapterService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void setSearchPath(String tenantCode) {
        if (tenantCode == null || tenantCode.isEmpty()) return;
        try { jdbcTemplate.execute("SET search_path TO " + tenantCode + ", public"); } catch (Exception ignored) {}
    }

    /**
     * 将对象表单JSON映射为Flowable变量
     * @param objectId 对象ID（优先）
     * @param objectCode 对象编码（当objectId为空时使用）
     * @param formData 表单JSON：前端提交的 key->value
     */
    public Map<String, Object> toFlowableVariables(String objectId, String objectCode, Map<String, Object> formData) {
        String resolvedObjectId = objectId;
        if (resolvedObjectId == null || resolvedObjectId.isEmpty()) {
            List<Map<String, Object>> o = jdbcTemplate.queryForList("SELECT id FROM object_definitions WHERE code = ?", objectCode);
            resolvedObjectId = o.isEmpty() ? null : String.valueOf(o.get(0).get("id"));
        }
        if (resolvedObjectId == null) {
            return new HashMap<>(formData); // 兜底：直接返回
        }
        // 读取对象-字段关联以及字段定义（数据类型）
        String sql = "SELECT r.field_id, f.code, f.name, f.data_type FROM object_field_relations r " +
                "JOIN field_definitions f ON r.field_id = f.id WHERE r.object_id = ?";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, resolvedObjectId);
        Map<String, Object> variables = new HashMap<>();
        for (Map<String, Object> row : rows) {
            String code = String.valueOf(row.get("code"));
            String dataType = String.valueOf(row.get("data_type"));
            if (!formData.containsKey(code)) continue;
            Object raw = formData.get(code);
            Object casted = castValue(raw, dataType);
            variables.put(code, casted);
        }
        return variables;
    }

    private Object castValue(Object raw, String dataType) {
        if (raw == null) return null;
        try {
            switch (dataType) {
                case "NUMBER":
                    if (raw instanceof Number) return raw;
                    return new java.math.BigDecimal(String.valueOf(raw));
                case "BOOLEAN":
                    if (raw instanceof Boolean) return raw;
                    return Boolean.parseBoolean(String.valueOf(raw));
                case "DATE":
                    // 统一传字符串，Flowable可自动解析或由模型处理
                    return String.valueOf(raw);
                default:
                    return String.valueOf(raw);
            }
        } catch (Exception e) {
            return String.valueOf(raw);
        }
    }
}



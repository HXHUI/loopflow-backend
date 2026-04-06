package com.loopflow.metadata.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.sql.Statement;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 字段定义管理控制器
 * 管理字段库（field_definitions 表）
 */
@RestController
@RequestMapping("/api/v1/metadata/fields")
public class FieldDefinitionController {

    @Autowired(required = false)
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    private JdbcTemplate getJdbcTemplate() {
        return tenantJdbcTemplate != null ? tenantJdbcTemplate : jdbcTemplate;
    }

    private static final Set<String> ALLOWED_SORT_COLUMNS = new HashSet<>(Arrays.asList(
            "code", "name", "data_type", "status", "created_at"
    ));

    private String normalizeSchemaName(String tenantCode) {
        if (tenantCode == null) return null;
        String normalized = tenantCode.toLowerCase();
        return normalized.startsWith("tenant_") ? normalized : ("tenant_" + normalized);
    }

    private void setSearchPath(String tenantCode) {
        JdbcTemplate template = getJdbcTemplate();
        if (template == null) return;
        
        String schema = normalizeSchemaName(tenantCode);
        if (schema == null || schema.isEmpty()) return;
        
        template.execute((ConnectionCallback<Void>) con -> {
            try (Statement s = con.createStatement()) {
                s.execute("SET search_path TO \"" + schema + "\" , public");
            }
            return null;
        });
    }

    @GetMapping
    public Map<String, Object> listFields(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(value = "sortBy", required = false, defaultValue = "created_at") String sortBy,
            @RequestParam(value = "order", required = false, defaultValue = "desc") String order,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "dataType", required = false) String dataType,
            @RequestParam(value = "status", required = false) String status
    ) {
        JdbcTemplate template = getJdbcTemplate();
        if (template == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "数据库连接未配置");
            return error;
        }

        setSearchPath(tenantCode);

        int pageNum = page != null && page > 0 ? page : 1;
        int pageSize = size != null && size > 0 ? size : 10;
        int offset = (pageNum - 1) * pageSize;

        String sortColumn = ALLOWED_SORT_COLUMNS.contains(sortBy) ? sortBy : "created_at";
        String sortOrder = "asc".equalsIgnoreCase(order) ? "ASC" : "DESC";

        List<Object> params = new ArrayList<>();
        List<String> where = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            where.add("(LOWER(code) LIKE ? OR LOWER(name) LIKE ?)");
            String like = "%" + search.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (dataType != null && !dataType.trim().isEmpty()) {
            where.add("data_type = ?");
            params.add(dataType.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            where.add("status = ?");
            params.add(status.trim());
        }

        String whereSql = where.isEmpty() ? "" : (" WHERE " + String.join(" AND ", where));

        String countSql = "SELECT COUNT(*) FROM field_definitions" + whereSql;
        Integer total = template.queryForObject(countSql, Integer.class, params.toArray());
        if (total == null) total = 0;

        String sql = "SELECT id, code, name, data_type, data_format, validation_rules, computed_expression, " +
                "default_value, reference_object_type, reference_display_field, category, tags, description, " +
                "status, created_at, updated_at " +
                "FROM field_definitions" + whereSql +
                " ORDER BY " + sortColumn + " " + sortOrder +
                " LIMIT ? OFFSET ?";

        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(pageSize);
        pageParams.add(offset);

        List<Map<String, Object>> records = template.queryForList(sql, pageParams.toArray());

        Map<String, Object> resp = new HashMap<>();
        resp.put("records", records);
        resp.put("total", total);
        resp.put("page", pageNum);
        resp.put("size", pageSize);
        return resp;
    }

    @PostMapping
    public Map<String, Object> createField(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @RequestBody Map<String, Object> body) {
        JdbcTemplate template = getJdbcTemplate();
        if (template == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "数据库连接未配置");
            return error;
        }

        setSearchPath(tenantCode);
        String id = UUID.randomUUID().toString().replace("-", "");
        String code = asString(body.get("code"));
        String name = asString(body.get("name"));
        String dataType = asString(body.get("data_type"));
        String dataFormat = asString(body.get("data_format"));
        String description = asString(body.get("description"));
        String status = asStringOrDefault(body.get("status"), "ACTIVE");
        String category = asString(body.get("category"));
        String defaultValue = asString(body.get("default_value"));
        String referenceObjectType = asString(body.get("reference_object_type"));
        String referenceDisplayField = asString(body.get("reference_display_field"));
        
        // 处理JSON字段
        Object validationRules = body.get("validation_rules");
        Object computedExpression = body.get("computed_expression");
        Object tags = body.get("tags");

        String sql = "INSERT INTO field_definitions (id, code, name, data_type, data_format, validation_rules, " +
                "computed_expression, default_value, reference_object_type, reference_display_field, category, " +
                "tags, description, status, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?::json, ?::json, ?, ?, ?, ?, ?::json, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";
        template.update(sql, id, code, name, dataType, dataFormat, 
                validationRules != null ? toJsonString(validationRules) : null,
                computedExpression != null ? toJsonString(computedExpression) : null,
                defaultValue, referenceObjectType, referenceDisplayField, category,
                tags != null ? toJsonString(tags) : null, description, status);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("id", id);
        return resp;
    }

    @PutMapping("/{id}")
    public Map<String, Object> updateField(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        JdbcTemplate template = getJdbcTemplate();
        if (template == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "数据库连接未配置");
            return error;
        }

        setSearchPath(tenantCode);
        String code = asString(body.get("code"));
        String name = asString(body.get("name"));
        String dataType = asString(body.get("data_type"));
        String dataFormat = asString(body.get("data_format"));
        String description = asString(body.get("description"));
        String status = asString(body.get("status"));
        String category = asString(body.get("category"));
        String defaultValue = asString(body.get("default_value"));
        String referenceObjectType = asString(body.get("reference_object_type"));
        String referenceDisplayField = asString(body.get("reference_display_field"));
        
        Object validationRules = body.get("validation_rules");
        Object computedExpression = body.get("computed_expression");
        Object tags = body.get("tags");

        List<String> sets = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (code != null) { sets.add("code = ?"); params.add(code); }
        if (name != null) { sets.add("name = ?"); params.add(name); }
        if (dataType != null) { sets.add("data_type = ?"); params.add(dataType); }
        if (dataFormat != null) { sets.add("data_format = ?"); params.add(dataFormat); }
        if (description != null) { sets.add("description = ?"); params.add(description); }
        if (status != null) { sets.add("status = ?"); params.add(status); }
        if (category != null) { sets.add("category = ?"); params.add(category); }
        if (defaultValue != null) { sets.add("default_value = ?"); params.add(defaultValue); }
        if (referenceObjectType != null) { sets.add("reference_object_type = ?"); params.add(referenceObjectType); }
        if (referenceDisplayField != null) { sets.add("reference_display_field = ?"); params.add(referenceDisplayField); }
        if (validationRules != null) { sets.add("validation_rules = ?::json"); params.add(toJsonString(validationRules)); }
        if (computedExpression != null) { sets.add("computed_expression = ?::json"); params.add(toJsonString(computedExpression)); }
        if (tags != null) { sets.add("tags = ?::json"); params.add(toJsonString(tags)); }
        sets.add("updated_at = CURRENT_TIMESTAMP");

        String sql = "UPDATE field_definitions SET " + sets.stream().collect(Collectors.joining(", ")) + " WHERE id = ?";
        params.add(id);
        template.update(sql, params.toArray());

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("id", id);
        return resp;
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteField(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("id") String id) {
        JdbcTemplate template = getJdbcTemplate();
        if (template == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "数据库连接未配置");
            return error;
        }

        setSearchPath(tenantCode);
        String sql = "DELETE FROM field_definitions WHERE id = ?";
        template.update(sql, id);
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return resp;
    }

    private String asString(Object v) {
        return v == null ? null : String.valueOf(v);
    }
    private String asStringOrDefault(Object v, String dft) {
        String s = asString(v);
        return (s == null || s.isEmpty()) ? dft : s;
    }
    private String toJsonString(Object obj) {
        if (obj == null) return null;
        if (obj instanceof String) {
            // 如果已经是JSON字符串，直接返回
            String str = (String) obj;
            if (str.trim().startsWith("{") || str.trim().startsWith("[")) {
                return str;
            }
        }
        // 使用简单的JSON序列化
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}


package com.loopflow.metadata.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.sql.PreparedStatement;
import java.sql.Connection;
import org.postgresql.util.PGobject;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class FormLayoutService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void setSearchPath(String tenantCode) {
        if (tenantCode == null || tenantCode.isEmpty()) {
            return;
        }
        try {
            jdbcTemplate.execute("SET search_path TO " + tenantCode + ", public");
        } catch (Exception ignored) {
        }
    }

    public JsonNode getLayout(String objectId) throws Exception {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT layout FROM form_layouts WHERE object_id = ? LIMIT 1", objectId
        );
        if (rows.isEmpty()) {
            return objectMapper.readTree("{\"partitions\":[]}");
        }
        Object layoutObj = rows.get(0).get("layout");
        if (layoutObj == null) {
            return objectMapper.readTree("{\"partitions\":[]}");
        }
        return objectMapper.readTree(layoutObj.toString());
    }

    public void saveLayout(String objectId, JsonNode layout) throws Exception {
        // 校验字段ID合法性
        validateFieldIds(objectId, layout);

        List<Map<String, Object>> exist = jdbcTemplate.queryForList(
                "SELECT id FROM form_layouts WHERE object_id = ? LIMIT 1", objectId
        );
        String layoutJson = objectMapper.writeValueAsString(layout);
        PGobject jsonb = new PGobject();
        jsonb.setType("jsonb");
        jsonb.setValue(layoutJson);
        Timestamp now = Timestamp.from(Instant.now());
        if (exist.isEmpty()) {
            String id = java.util.UUID.randomUUID().toString().replace("-", "");
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO form_layouts (id, object_id, layout, version, created_at, updated_at) VALUES (?,?,?,?,?,?)"
                );
                ps.setString(1, id);
                ps.setString(2, objectId);
                ps.setObject(3, jsonb);
                ps.setInt(4, 1);
                ps.setTimestamp(5, now);
                ps.setTimestamp(6, now);
                return ps;
            });
        } else {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "UPDATE form_layouts SET layout = ?, updated_at = ? WHERE object_id = ?"
                );
                ps.setObject(1, jsonb);
                ps.setTimestamp(2, now);
                ps.setString(3, objectId);
                return ps;
            });
        }
    }

    // ===== 便捷分区/字段维护 =====
    public JsonNode listPartitions(String objectId) throws Exception {
        JsonNode layout = getLayout(objectId);
        JsonNode partitions = layout.get("partitions");
        if (partitions == null || !partitions.isArray()) {
            return objectMapper.readTree("[]");
        }
        return partitions;
    }

    public void addOrUpdatePartition(String objectId, JsonNode partition) throws Exception {
        JsonNode layout = getLayout(objectId);
        if (layout.isNull() || !layout.isObject()) {
            layout = objectMapper.readTree("{\"partitions\":[]}");
        }
        JsonNode partitions = layout.withArray("partitions");
        String id = partition.hasNonNull("id") ? partition.get("id").asText() : null;
        if (id == null || id.isEmpty()) {
            id = java.util.UUID.randomUUID().toString().replace("-", "");
            ((com.fasterxml.jackson.databind.node.ObjectNode) partition).put("id", id);
        }
        // 替换或新增
        com.fasterxml.jackson.databind.node.ArrayNode array = (com.fasterxml.jackson.databind.node.ArrayNode) partitions;
        boolean replaced = false;
        for (int i = 0; i < array.size(); i++) {
            if (id.equals(array.get(i).path("id").asText())) {
                array.set(i, partition);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            array.add(partition);
        }
        saveLayout(objectId, layout);
    }

    public void deletePartition(String objectId, String partitionId) throws Exception {
        JsonNode layout = getLayout(objectId);
        com.fasterxml.jackson.databind.node.ArrayNode array = (com.fasterxml.jackson.databind.node.ArrayNode) layout.withArray("partitions");
        for (int i = 0; i < array.size(); i++) {
            if (partitionId.equals(array.get(i).path("id").asText())) {
                array.remove(i);
                break;
            }
        }
        saveLayout(objectId, layout);
    }

    public void addItem(String objectId, String partitionId, JsonNode item) throws Exception {
        JsonNode layout = getLayout(objectId);
        com.fasterxml.jackson.databind.node.ArrayNode partitions = (com.fasterxml.jackson.databind.node.ArrayNode) layout.withArray("partitions");
        for (JsonNode p : partitions) {
            if (partitionId.equals(p.path("id").asText())) {
                boolean isDetail = p.path("is_detail").asBoolean(false);
                com.fasterxml.jackson.databind.node.ArrayNode container = (com.fasterxml.jackson.databind.node.ArrayNode) (isDetail ? ((com.fasterxml.jackson.databind.node.ObjectNode) p).withArray("columns") : ((com.fasterxml.jackson.databind.node.ObjectNode) p).withArray("fields"));
                // 仅校验字段存在于关联集合
                String fieldId = item.path("field_id").asText(null);
                if (fieldId != null) {
                    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                            "SELECT 1 FROM object_field_relations WHERE object_id = ? AND field_id = ? LIMIT 1",
                            objectId, fieldId
                    );
                    if (rows.isEmpty()) {
                        throw new IllegalArgumentException("字段不在对象关联集合中: " + fieldId);
                    }
                }
                container.add(item);
                break;
            }
        }
        // 直接保存（无需再次字段结构校验）
        List<Map<String, Object>> exist = jdbcTemplate.queryForList(
                "SELECT id FROM form_layouts WHERE object_id = ? LIMIT 1", objectId
        );
        String layoutJson = objectMapper.writeValueAsString(layout);
        org.postgresql.util.PGobject jsonb = new org.postgresql.util.PGobject();
        jsonb.setType("jsonb");
        jsonb.setValue(layoutJson);
        java.sql.Timestamp now = java.sql.Timestamp.from(java.time.Instant.now());
        if (exist.isEmpty()) {
            String id = java.util.UUID.randomUUID().toString().replace("-", "");
            jdbcTemplate.update(connection -> {
                java.sql.PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO form_layouts (id, object_id, layout, version, created_at, updated_at) VALUES (?,?,?,?,?,?)"
                );
                ps.setString(1, id);
                ps.setString(2, objectId);
                ps.setObject(3, jsonb);
                ps.setInt(4, 1);
                ps.setTimestamp(5, now);
                ps.setTimestamp(6, now);
                return ps;
            });
        } else {
            jdbcTemplate.update(connection -> {
                java.sql.PreparedStatement ps = connection.prepareStatement(
                        "UPDATE form_layouts SET layout = ?, updated_at = ? WHERE object_id = ?"
                );
                ps.setObject(1, jsonb);
                ps.setTimestamp(2, now);
                ps.setString(3, objectId);
                return ps;
            });
        }
    }

    public void updateItem(String objectId, String partitionId, String fieldId, JsonNode item) throws Exception {
        JsonNode layout = getLayout(objectId);
        com.fasterxml.jackson.databind.node.ArrayNode partitions = (com.fasterxml.jackson.databind.node.ArrayNode) layout.withArray("partitions");
        for (JsonNode p : partitions) {
            if (partitionId.equals(p.path("id").asText())) {
                boolean isDetail = p.path("is_detail").asBoolean(false);
                com.fasterxml.jackson.databind.node.ArrayNode container = (com.fasterxml.jackson.databind.node.ArrayNode) (isDetail ? ((com.fasterxml.jackson.databind.node.ObjectNode) p).withArray("columns") : ((com.fasterxml.jackson.databind.node.ObjectNode) p).withArray("fields"));
                for (int i = 0; i < container.size(); i++) {
                    if (fieldId.equals(container.get(i).path("field_id").asText())) {
                        container.set(i, item);
                        break;
                    }
                }
                break;
            }
        }
        saveLayout(objectId, layout);
    }

    public void deleteItem(String objectId, String partitionId, String fieldId) throws Exception {
        JsonNode layout = getLayout(objectId);
        com.fasterxml.jackson.databind.node.ArrayNode partitions = (com.fasterxml.jackson.databind.node.ArrayNode) layout.withArray("partitions");
        for (JsonNode p : partitions) {
            if (partitionId.equals(p.path("id").asText())) {
                boolean isDetail = p.path("is_detail").asBoolean(false);
                com.fasterxml.jackson.databind.node.ArrayNode container = (com.fasterxml.jackson.databind.node.ArrayNode) (isDetail ? ((com.fasterxml.jackson.databind.node.ObjectNode) p).withArray("columns") : ((com.fasterxml.jackson.databind.node.ObjectNode) p).withArray("fields"));
                for (int i = 0; i < container.size(); i++) {
                    if (fieldId.equals(container.get(i).path("field_id").asText())) {
                        container.remove(i);
                        break;
                    }
                }
                break;
            }
        }
        saveLayout(objectId, layout);
    }
    private void validateFieldIds(String objectId, JsonNode layout) throws Exception {
        // 允许空布局
        if (layout == null || layout.isNull()) return;
        JsonNode partitions = layout.get("partitions");
        if (partitions == null || !partitions.isArray()) return;

        // 查询该对象允许的字段ID集合
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT field_id FROM object_field_relations WHERE object_id = ?", objectId
        );
        Set<String> validFieldIds = new HashSet<>();
        for (Map<String, Object> row : rows) {
            Object v = row.get("field_id");
            if (v != null) validFieldIds.add(v.toString());
        }

        for (JsonNode p : partitions) {
            boolean isDetail = p.hasNonNull("is_detail") && p.get("is_detail").asBoolean(false);
            if (isDetail) {
                if (p.has("fields") && p.get("fields").isArray()) {
                    throw new IllegalArgumentException("明细分区不可使用fields，应使用columns");
                }
                JsonNode columns = p.get("columns");
                if (columns != null && columns.isArray()) {
                    for (JsonNode c : columns) {
                        String fieldId = c.hasNonNull("field_id") ? c.get("field_id").asText() : null;
                        if (fieldId != null && !validFieldIds.contains(fieldId)) {
                            throw new IllegalArgumentException("字段不在对象关联集合中: " + fieldId);
                        }
                    }
                }
            } else {
                if (p.has("columns") && p.get("columns").isArray()) {
                    throw new IllegalArgumentException("普通分区不可使用columns，应使用fields");
                }
                JsonNode fields = p.get("fields");
                if (fields != null && fields.isArray()) {
                    for (JsonNode f : fields) {
                        String fieldId = f.hasNonNull("field_id") ? f.get("field_id").asText() : null;
                        if (fieldId != null && !validFieldIds.contains(fieldId)) {
                            throw new IllegalArgumentException("字段不在对象关联集合中: " + fieldId);
                        }
                    }
                }
            }
        }
    }
}



package com.loopflow.metadata.controller;

import com.loopflow.metadata.entity.ObjectFieldRelation;
import com.loopflow.metadata.service.ObjectFieldRelationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 对象字段关联API控制器（使用 object_field_relations 表）
 */
@RestController
@RequestMapping("/api/v1/metadata")
public class AttributeDefinitionController {
    
    @Autowired
    private ObjectFieldRelationService objectFieldRelationService;
    
    @Autowired(required = false)
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;
    
    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;
    
    private JdbcTemplate getJdbcTemplate() {
        return tenantJdbcTemplate != null ? tenantJdbcTemplate : jdbcTemplate;
    }
    
    /**
     * 规范化schema名称
     */
    private String normalizeSchemaName(String tenantCode) {
        if (tenantCode == null) return null;
        String normalized = tenantCode.toLowerCase();
        return normalized.startsWith("tenant_") ? normalized : ("tenant_" + normalized);
    }
    
    /**
     * 设置 search_path
     */
    private void setSearchPath(String tenantCode) {
        JdbcTemplate template = getJdbcTemplate();
        if (template == null) return;
        
        String schema = normalizeSchemaName(tenantCode);
        if (schema == null || schema.isEmpty()) return;
        
        try {
            template.execute("SET search_path TO \"" + schema + "\", public");
        } catch (Exception e) {
            // 忽略错误
        }
    }
    
    /**
     * 关联字段到对象
     */
    @PostMapping("/objects/{objectId}/attributes")
    public ResponseEntity<Map<String, Object>> createRelation(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId, 
            @RequestBody Map<String, Object> body) {
        try {
            setSearchPath(tenantCode);
            
            String fieldId = (String) body.get("field_id");
            String fieldCode = (String) body.get("field_code");
            Boolean isRequired = body.get("is_required") != null ? 
                Boolean.parseBoolean(body.get("is_required").toString()) : false;
            Integer displayOrder = body.get("display_order") != null ? 
                Integer.parseInt(body.get("display_order").toString()) : 0;
            
            // 如果没有提供 fieldId，但提供了 fieldCode，先查询字段ID
            if (fieldId == null && fieldCode != null) {
                JdbcTemplate template = getJdbcTemplate();
                if (template != null) {
                    String sql = "SELECT id FROM field_definitions WHERE code = ?";
                    List<Map<String, Object>> fields = template.queryForList(sql, fieldCode);
                    if (!fields.isEmpty()) {
                        fieldId = (String) fields.get(0).get("id");
                    }
                }
            }
            
            if (fieldId == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "字段ID或字段编码不能为空");
                return ResponseEntity.badRequest().body(error);
            }
            
            // 检查关系是否已存在
            if (objectFieldRelationService.relationExists(objectId, fieldId)) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "该字段已关联到当前对象");
                return ResponseEntity.badRequest().body(error);
            }
            
            ObjectFieldRelation relation = new ObjectFieldRelation();
            relation.setObjectId(objectId);
            relation.setFieldId(fieldId);
            relation.setIsRequired(isRequired);
            relation.setDisplayOrder(displayOrder);
            
            ObjectFieldRelation created = objectFieldRelationService.createRelation(relation);
            
            // 获取字段详细信息
            Map<String, Object> relationWithField = enrichRelationWithFieldInfo(created, tenantCode);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "字段关联成功");
            result.put("data", relationWithField);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "关联字段失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 根据对象ID获取关联的字段列表
     */
    @GetMapping("/objects/{objectId}/attributes")
    public ResponseEntity<Map<String, Object>> getAttributesByObjectId(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId) {
        try {
            setSearchPath(tenantCode);
            
            List<ObjectFieldRelation> relations = objectFieldRelationService.getRelationsByObjectId(objectId);
            
            // 关联字段详细信息
            List<Map<String, Object>> enrichedRelations = relations.stream()
                .map(relation -> enrichRelationWithFieldInfo(relation, tenantCode))
                .filter(item -> item != null)
                .collect(Collectors.toList());
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("count", enrichedRelations.size());
            result.put("data", enrichedRelations);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取关联字段失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 根据对象编码获取字段列表
     */
    @GetMapping("/objects/by-code/{objectCode}/attributes")
    public ResponseEntity<Map<String, Object>> getAttributesByObjectCode(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectCode") String objectCode) {
        try {
            setSearchPath(tenantCode);
            
            // 先根据编码查询对象ID
            JdbcTemplate template = getJdbcTemplate();
            if (template == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "数据库连接未配置");
                return ResponseEntity.status(500).body(error);
            }
            
            String sql = "SELECT id FROM object_definitions WHERE code = ?";
            List<Map<String, Object>> objects = template.queryForList(sql, objectCode);
            
            if (objects.isEmpty()) {
                Map<String, Object> result = new HashMap<>();
                result.put("success", true);
                result.put("count", 0);
                result.put("data", new java.util.ArrayList<>());
                return ResponseEntity.ok(result);
            }
            
            String objectId = (String) objects.get(0).get("id");
            return getAttributesByObjectId(tenantCode, objectId);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取字段定义失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 更新字段关联
     */
    @PutMapping("/attributes/{id}")
    public ResponseEntity<Map<String, Object>> updateRelation(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("id") String id, 
            @RequestBody Map<String, Object> body) {
        try {
            setSearchPath(tenantCode);
            
            ObjectFieldRelation relation = objectFieldRelationService.getRelationById(id);
            if (relation == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "未找到关联记录");
                return ResponseEntity.status(404).body(error);
            }
            
            if (body.containsKey("is_required")) {
                relation.setIsRequired(Boolean.parseBoolean(body.get("is_required").toString()));
            }
            if (body.containsKey("display_order")) {
                relation.setDisplayOrder(Integer.parseInt(body.get("display_order").toString()));
            }
            if (body.containsKey("field_options")) {
                relation.setFieldOptions(body.get("field_options").toString());
            }
            
            ObjectFieldRelation updated = objectFieldRelationService.updateRelation(relation);
            Map<String, Object> relationWithField = enrichRelationWithFieldInfo(updated, tenantCode);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "字段关联更新成功");
            result.put("data", relationWithField);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "更新字段关联失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 删除字段关联
     */
    @DeleteMapping("/attributes/{id}")
    public ResponseEntity<Map<String, Object>> deleteRelation(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("id") String id) {
        try {
            setSearchPath(tenantCode);
            
            boolean deleted = objectFieldRelationService.deleteRelation(id);
            Map<String, Object> result = new HashMap<>();
            if (deleted) {
                result.put("success", true);
                result.put("message", "字段关联删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除字段关联失败，未找到ID");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "删除字段关联失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 关联字段详细信息（通过JOIN field_definitions表）
     */
    private Map<String, Object> enrichRelationWithFieldInfo(ObjectFieldRelation relation, String tenantCode) {
        if (relation == null) return null;
        
        Map<String, Object> enriched = new HashMap<>();
        enriched.put("id", relation.getId());
        enriched.put("object_id", relation.getObjectId());
        enriched.put("field_id", relation.getFieldId());
        enriched.put("is_required", relation.getIsRequired());
        enriched.put("display_order", relation.getDisplayOrder());
        enriched.put("field_options", relation.getFieldOptions());
        
        // 查询字段详细信息
        JdbcTemplate template = getJdbcTemplate();
        if (template != null && relation.getFieldId() != null) {
            try {
                String sql = "SELECT code, name, data_type, data_format, category, description, status " +
                           "FROM field_definitions WHERE id = ?";
                List<Map<String, Object>> fields = template.queryForList(sql, relation.getFieldId());
                if (!fields.isEmpty()) {
                    Map<String, Object> field = fields.get(0);
                    enriched.put("code", field.get("code"));
                    enriched.put("name", field.get("name"));
                    enriched.put("data_type", field.get("data_type"));
                    enriched.put("data_format", field.get("data_format"));
                    enriched.put("category", field.get("category"));
                    enriched.put("description", field.get("description"));
                    enriched.put("status", field.get("status"));
                }
            } catch (Exception e) {
                // 忽略错误，字段信息可选
            }
        }
        
        return enriched;
    }
}

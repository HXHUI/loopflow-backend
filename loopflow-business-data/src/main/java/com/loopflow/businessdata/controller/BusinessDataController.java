package com.loopflow.businessdata.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.loopflow.businessdata.entity.BusinessObject;
import com.loopflow.businessdata.service.BusinessDataService;
import com.loopflow.businessdata.service.SchemaInitService;
import com.loopflow.businessdata.util.UserContextUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 业务数据控制器
 */
@RestController
@RequestMapping("/api/v1/data")
public class BusinessDataController {
    
    @Autowired
    private BusinessDataService businessDataService;
    
    @Autowired
    private SchemaInitService schemaInitService;
    
    /**
     * 创建业务数据
     * POST /api/v1/data/{objectCode}
     */
    @PostMapping("/{objectCode}")
    public ResponseEntity<Map<String, Object>> create(
            @PathVariable("objectCode") String objectCode,
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request) {
        try {
            System.out.println("BusinessDataController.create: 开始创建数据, objectCode=" + objectCode);
            System.out.println("BusinessDataController.create: payload keys=" + payload.keySet());
            
            // 从请求头获取当前用户ID和租户代码
            String createdBy = UserContextUtil.getCurrentUserId(request);
            System.out.println("BusinessDataController.create: createdBy=" + createdBy);
            if (createdBy == null || createdBy.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "无法获取当前用户信息，请确保请求头中包含X-User-Id或有效的Authorization token");
                return ResponseEntity.status(401).body(error);
            }
            
            String tenantCode = UserContextUtil.getTenantCode(request);
            System.out.println("BusinessDataController.create: tenantCode=" + tenantCode);
            if (tenantCode == null || tenantCode.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "无法获取租户代码，请确保请求头中包含X-Tenant-Code");
                return ResponseEntity.status(400).body(error);
            }
            
            String schemaName = UserContextUtil.normalizeSchemaName(tenantCode);
            System.out.println("BusinessDataController.create: schemaName=" + schemaName);
            
            // 从payload获取经办人ID（可选）
            String operatorId = (String) payload.get("operatorId");
            System.out.println("BusinessDataController.create: operatorId=" + operatorId);
            
            System.out.println("BusinessDataController.create: 调用businessDataService.save");
            BusinessObject bo = businessDataService.save(objectCode, payload, createdBy, operatorId, schemaName);
            
            System.out.println("BusinessDataController.create: 保存成功, id=" + bo.getId() + ", documentNo=" + bo.getDocumentNo());
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("id", bo.getId());
            result.put("objectCode", bo.getObjectCode());
            result.put("documentNo", bo.getDocumentNo());
            result.put("message", "业务数据保存成功");
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            System.err.println("BusinessDataController.create: 保存失败 - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "保存业务数据失败: " + e.getMessage());
            if (e.getCause() != null) {
                error.put("cause", e.getCause().getMessage());
            }
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 更新业务数据
     * PUT /api/v1/data/{objectCode}/{id}
     */
    @PutMapping("/{objectCode}/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @PathVariable("objectCode") String objectCode,
            @PathVariable("id") String id,
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request) {
        try {
            // 从请求头获取当前用户ID
            String updatedBy = UserContextUtil.getCurrentUserId(request);
            if (updatedBy == null || updatedBy.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "无法获取当前用户信息，请确保请求头中包含X-User-Id或有效的Authorization token");
                return ResponseEntity.status(401).body(error);
            }
            
            BusinessObject bo = businessDataService.update(objectCode, id, payload, updatedBy);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("id", bo.getId());
            result.put("objectCode", bo.getObjectCode());
            result.put("message", "业务数据更新成功");
            
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(404).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "更新业务数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 根据ID查询业务数据
     * GET /api/v1/data/{objectCode}/{id}
     */
    @GetMapping("/{objectCode}/{id}")
    public ResponseEntity<Map<String, Object>> getById(
            @PathVariable("objectCode") String objectCode,
            @PathVariable("id") String id) {
        try {
            Map<String, Object> data = businessDataService.getById(objectCode, id);
            
            if (data == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "业务数据不存在");
                return ResponseEntity.status(404).body(error);
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("data", data);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "查询业务数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 分页查询业务数据
     * GET /api/v1/data/{objectCode}?page=1&size=10
     */
    @GetMapping("/{objectCode}")
    public ResponseEntity<Map<String, Object>> list(
            @PathVariable("objectCode") String objectCode,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpServletRequest request) {
        try {
            String tenantCode = UserContextUtil.getTenantCode(request);
            System.out.println("BusinessDataController.list: objectCode=" + objectCode + ", page=" + page + ", size=" + size + ", tenantCode=" + tenantCode);
            
            Page<BusinessObject> pageResult = businessDataService.list(objectCode, page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("records", businessDataService.toDisplayRecords(pageResult.getRecords()));
            result.put("total", pageResult.getTotal());
            result.put("page", page);
            result.put("size", size);
            
            System.out.println("BusinessDataController.list: 返回成功，records数量=" + pageResult.getRecords().size() + ", total=" + pageResult.getTotal());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            System.err.println("BusinessDataController.list: 查询失败 - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "查询业务数据列表失败: " + e.getMessage());
            if (e.getCause() != null) {
                error.put("cause", e.getCause().getMessage());
            }
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 删除业务数据
     * DELETE /api/v1/data/{objectCode}/{id}
     */
    @DeleteMapping("/{objectCode}/{id}")
    public ResponseEntity<Map<String, Object>> delete(
            @PathVariable("objectCode") String objectCode,
            @PathVariable("id") String id) {
        try {
            boolean deleted = businessDataService.delete(objectCode, id);
            
            if (!deleted) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "业务数据不存在或对象编码不匹配");
                return ResponseEntity.status(404).body(error);
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "业务数据删除成功");
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "删除业务数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 初始化当前租户 schema 下的业务数据表
     * POST /api/v1/data/schema/init
     * 需在请求头携带 X-Tenant-Code
     */
    @PostMapping("/schema/init")
    public ResponseEntity<Map<String, Object>> initSchemaTables(@RequestHeader("X-Tenant-Code") String tenantCode) {
        try {
            // 统一规则：不自动添加前缀，直接使用租户代码作为 schema 名（大小写保持传入规则或按需转小写）
            String schemaName = tenantCode;
            schemaInitService.createBusinessTables(schemaName);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "业务数据表已初始化");
            result.put("schema", schemaName);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "初始化业务数据表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
}


package com.loopflow.metadata.controller;

import com.loopflow.metadata.entity.Tenant;
import com.loopflow.metadata.service.TenantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 租户管理API控制器
 */
@RestController
@RequestMapping("/api/tenants")
public class TenantController {
    
    @Autowired
    private TenantService tenantService;
    
    /**
     * 创建租户
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createTenant(@RequestBody Map<String, String> request) {
        try {
            String tenantName = request.get("tenantName");
            String tenantCode = request.get("tenantCode");
            String industryTemplate = request.getOrDefault("industryTemplate", "general");
            
            if (tenantName == null || tenantName.isEmpty()) {
                throw new IllegalArgumentException("租户名称不能为空");
            }
            if (tenantCode == null || tenantCode.isEmpty()) {
                throw new IllegalArgumentException("租户代码不能为空");
            }
            
            Tenant tenant = tenantService.createTenant(tenantName, tenantCode, industryTemplate);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "租户创建成功");
            result.put("data", tenant);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "创建租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 列出租户
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listTenants() {
        try {
            List<Tenant> tenants = tenantService.listTenants();
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("count", tenants.size());
            result.put("data", tenants);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取租户列表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 获取租户详情
     */
    @GetMapping("/{code}")
    public ResponseEntity<Map<String, Object>> getTenantByCode(@PathVariable String code) {
        try {
            Tenant tenant = tenantService.getTenantByCode(code);
            Map<String, Object> result = new HashMap<>();
            if (tenant != null) {
                result.put("success", true);
                result.put("data", tenant);
            } else {
                result.put("success", false);
                result.put("message", "未找到租户");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 更新租户
     */
    @PutMapping("/{code}")
    public ResponseEntity<Map<String, Object>> updateTenant(@PathVariable String code, @RequestBody Tenant tenant) {
        try {
            Tenant existingTenant = tenantService.getTenantByCode(code);
            if (existingTenant == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "租户不存在");
                return ResponseEntity.status(404).body(error);
            }
            
            tenant.setId(existingTenant.getId());
            tenant.setTenantCode(code); // 不允许修改租户代码
            Tenant updated = tenantService.updateTenant(tenant);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "租户更新成功");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "更新租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 删除租户
     */
    @DeleteMapping("/{code}")
    public ResponseEntity<Map<String, Object>> deleteTenant(@PathVariable String code) {
        try {
            Tenant tenant = tenantService.getTenantByCode(code);
            if (tenant == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "租户不存在");
                return ResponseEntity.status(404).body(error);
            }
            
            boolean deleted = tenantService.deleteTenant(tenant.getId());
            Map<String, Object> result = new HashMap<>();
            if (deleted) {
                result.put("success", true);
                result.put("message", "租户删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除租户失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "删除租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
}

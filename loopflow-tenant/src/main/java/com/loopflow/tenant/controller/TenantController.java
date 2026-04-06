package com.loopflow.tenant.controller;

import com.loopflow.tenant.entity.Tenant;
import com.loopflow.tenant.service.TenantService;
import com.loopflow.tenant.service.TenantCodeGeneratorService;
import com.loopflow.tenant.service.PlatformUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 租户管理API控制器
 */
@RestController
@RequestMapping("/api/v1/tenant")
public class TenantController {

    @Autowired
    private TenantService tenantService;

    @Autowired
    private TenantCodeGeneratorService tenantCodeGeneratorService;
    
    @Autowired
    private PlatformUserService platformUserService;

    @Value("${workflow.base-url:http://localhost:8082}")
    private String workflowBaseUrl;

    @Value("${business.base-url:http://localhost:8083}")
    private String businessBaseUrl;

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "LoopFlow Tenant Service (Database Version)");
        response.put("timestamp", java.time.LocalDateTime.now().toString());
        return response;
    }

    /**
     * 生成租户代码
     */
    @GetMapping("/generate-code")
    public ResponseEntity<Map<String, Object>> generateTenantCode(
            @RequestParam(value = "prefix", required = false) String prefix) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantCode;
            if (prefix != null && !prefix.trim().isEmpty()) {
                tenantCode = tenantCodeGeneratorService.generateCustomTenantCode(prefix);
            } else {
                tenantCode = tenantCodeGeneratorService.generateTenantCode();
            }
            
            result.put("success", true);
            result.put("tenantCode", tenantCode);
            result.put("message", "租户代码生成成功");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "生成租户代码失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 验证租户代码
     */
    @GetMapping("/validate-code")
    public ResponseEntity<Map<String, Object>> validateTenantCode(
            @RequestParam("tenantCode") String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean isValid = tenantCodeGeneratorService.validateTenantCodeFormat(tenantCode);
            boolean isAvailable = tenantCodeGeneratorService.isTenantCodeAvailable(tenantCode);
            
            result.put("success", true);
            result.put("isValid", isValid);
            result.put("isAvailable", isAvailable);
            result.put("message", isValid ? (isAvailable ? "租户代码可用" : "租户代码已存在") : "租户代码格式不正确");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "验证租户代码失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 注册租户
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> registerTenant(@RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tenantName = (String) request.get("tenantName");
            String tenantCode = (String) request.get("tenantCode");
            String industryTemplate = (String) request.getOrDefault("industryTemplate", "general");
            String adminPassword = (String) request.get("adminPassword");

            // 验证租户名称
            if (tenantName == null || tenantName.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "租户名称不能为空");
                return ResponseEntity.badRequest().body(result);
            }

            // 验证管理员密码
            if (adminPassword == null || adminPassword.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "管理员密码不能为空");
                return ResponseEntity.badRequest().body(result);
            }

            if (adminPassword.length() < 6 || adminPassword.length() > 20) {
                result.put("success", false);
                result.put("message", "密码长度必须在6-20位之间");
                return ResponseEntity.badRequest().body(result);
            }

            // 处理租户代码
            if (tenantCode == null || tenantCode.trim().isEmpty()) {
                // 自动生成租户代码
                String customPrefix = (String) request.get("tenantCodePrefix");
                if (customPrefix != null && !customPrefix.trim().isEmpty()) {
                    tenantCode = tenantCodeGeneratorService.generateCustomTenantCode(customPrefix);
                } else {
                    tenantCode = tenantCodeGeneratorService.generateTenantCode();
                }
            } else {
                // 验证用户提供的租户代码
                if (!tenantCodeGeneratorService.validateTenantCodeFormat(tenantCode)) {
                    result.put("success", false);
                    result.put("message", "租户代码格式不正确，只能包含字母、数字和下划线，长度3-50位");
                    return ResponseEntity.badRequest().body(result);
                }
                
                if (!tenantCodeGeneratorService.isTenantCodeAvailable(tenantCode)) {
                    result.put("success", false);
                    result.put("message", "租户代码已存在，请使用其他代码或留空自动生成");
                    return ResponseEntity.badRequest().body(result);
                }
            }

            // 获取联系信息
            String contactPerson = (String) request.get("contactPerson");
            String contactPhone = (String) request.get("contactPhone");
            String contactEmail = (String) request.get("contactEmail");
            
            Tenant tenant = tenantService.registerTenant(tenantName, tenantCode, industryTemplate, adminPassword, 
                                                        contactPerson, contactPhone, contactEmail);
            
            // 设置其他字段
            tenant.setAddress((String) request.get("address"));
            tenant.setDescription((String) request.get("description"));
            
            // 更新租户信息
            tenantService.updateById(tenant);
            
            // 获取创建的平台用户信息
            Map<String, Object> adminUserInfo = platformUserService.getTenantAdminUser(tenantCode);
            
            result.put("success", true);
            result.put("message", "租户注册成功");
            result.put("data", tenant);
            result.put("generatedTenantCode", tenantCode); // 返回生成的租户代码
            
            // 异步/非阻塞：调用工作流服务为该租户初始化 Flowable 表（幂等）
            try {
                java.net.http.HttpClient http = java.net.http.HttpClient.newHttpClient();
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(workflowBaseUrl + "/api/v1/workflow/schema/init"))
                        .header("X-Tenant-Code", tenantCode)
                        .POST(java.net.http.HttpRequest.BodyPublishers.noBody())
                        .build();
                http.sendAsync(req, java.net.http.HttpResponse.BodyHandlers.discarding())
                        .exceptionally(ex -> {
                            // 仅记录，不影响主流程
                            System.err.println("[TenantController] init workflow schema failed: " + ex.getMessage());
                            return null;
                        });

                // 初始化业务数据表（在目标业务服务内切换到租户schema创建表）
                java.net.http.HttpRequest bizReq = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(businessBaseUrl + "/api/v1/data/schema/init"))
                        .header("X-Tenant-Code", tenantCode)
                        .POST(java.net.http.HttpRequest.BodyPublishers.noBody())
                        .build();
                http.sendAsync(bizReq, java.net.http.HttpResponse.BodyHandlers.discarding())
                        .exceptionally(ex -> {
                            System.err.println("[TenantController] init business tables failed: " + ex.getMessage());
                            return null;
                        });
            } catch (Exception ex) {
                System.err.println("[TenantController] schedule workflow init failed: " + ex.getMessage());
            }

            // 返回平台用户信息
            if (adminUserInfo != null) {
                Map<String, Object> userInfo = new HashMap<>();
                userInfo.put("username", adminUserInfo.get("username"));
                userInfo.put("email", adminUserInfo.get("email"));
                userInfo.put("realName", adminUserInfo.get("real_name"));
                userInfo.put("phone", adminUserInfo.get("phone"));
                userInfo.put("loginHint", "请使用用户名和您设置的密码登录各应用系统");
                result.put("adminUser", userInfo);
            }
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "注册租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取租户详情
     */
    @GetMapping("/{tenantCode}")
    public ResponseEntity<Map<String, Object>> getTenant(@PathVariable String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            Tenant tenant = tenantService.getTenantByCode(tenantCode);
            if (tenant != null) {
                result.put("success", true);
                result.put("data", tenant);
            } else {
                result.put("success", false);
                result.put("message", "未找到租户");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取所有租户列表（支持分页和搜索）
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listTenants(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(value = "order", defaultValue = "desc") String order) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Tenant> allTenants = tenantService.listTenants();
            
            // 搜索过滤
            List<Tenant> filteredTenants = allTenants;
            if (keyword != null && !keyword.trim().isEmpty()) {
                String searchKeyword = keyword.toLowerCase();
                filteredTenants = allTenants.stream()
                    .filter(tenant -> 
                        tenant.getTenantName().toLowerCase().contains(searchKeyword) ||
                        tenant.getTenantCode().toLowerCase().contains(searchKeyword) ||
                        (tenant.getContactEmail() != null && tenant.getContactEmail().toLowerCase().contains(searchKeyword))
                    )
                    .collect(java.util.stream.Collectors.toList());
            }
            
            // 排序处理（默认按创建时间倒序）
            java.util.Comparator<Tenant> comparator;
            switch (sortBy) {
                case "tenantCode":
                    comparator = java.util.Comparator.comparing(Tenant::getTenantCode, String.CASE_INSENSITIVE_ORDER);
                    break;
                case "tenantName":
                    comparator = java.util.Comparator.comparing(Tenant::getTenantName, String.CASE_INSENSITIVE_ORDER);
                    break;
                case "contactEmail":
                    comparator = java.util.Comparator.comparing(t -> t.getContactEmail() == null ? "" : t.getContactEmail(), String.CASE_INSENSITIVE_ORDER);
                    break;
                case "createdAt":
                default:
                    comparator = java.util.Comparator.comparing(Tenant::getCreatedAt);
            }
            if ("desc".equalsIgnoreCase(order)) {
                comparator = comparator.reversed();
            }
            filteredTenants.sort(comparator);
            
            // 分页处理
            int totalCount = filteredTenants.size();
            int startIndex = (page - 1) * size;
            int endIndex = Math.min(startIndex + size, totalCount);
            
            List<Tenant> pagedTenants = startIndex < totalCount ? 
                filteredTenants.subList(startIndex, endIndex) : 
                new java.util.ArrayList<>();
            
            // 统一返回格式：{records, total, page, size}
            result.put("records", pagedTenants);
            result.put("total", totalCount);
            result.put("page", page);
            result.put("size", size);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            // 统一返回格式，错误时返回空列表
            result.put("records", new java.util.ArrayList<>());
            result.put("total", 0);
            result.put("page", page);
            result.put("size", size);
            result.put("error", "获取租户列表失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 更新租户信息
     */
    @PutMapping("/{tenantCode}")
    public ResponseEntity<Map<String, Object>> updateTenant(@PathVariable String tenantCode, @RequestBody Tenant tenant) {
        Map<String, Object> result = new HashMap<>();
        try {
            Tenant existingTenant = tenantService.getTenantByCode(tenantCode);
            if (existingTenant == null) {
                result.put("success", false);
                result.put("message", "租户不存在");
                return ResponseEntity.status(404).body(result);
            }

            tenant.setId(existingTenant.getId());
            tenant.setTenantCode(tenantCode); // 不允许修改租户代码
            Tenant updated = tenantService.updateTenant(tenant);

            result.put("success", true);
            result.put("message", "租户更新成功");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 删除租户 (逻辑删除)
     */
    @DeleteMapping("/{tenantCode}")
    public ResponseEntity<Map<String, Object>> deleteTenant(@PathVariable String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            Tenant tenant = tenantService.getTenantByCode(tenantCode);
            if (tenant == null) {
                result.put("success", false);
                result.put("message", "租户不存在");
                return ResponseEntity.status(404).body(result);
            }

            boolean deleted = tenantService.deleteTenant(tenant.getId());
            if (deleted) {
                result.put("success", true);
                result.put("message", "租户删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除租户失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 激活租户
     */
    @PostMapping("/{tenantCode}/activate")
    public ResponseEntity<Map<String, Object>> activateTenant(@PathVariable String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = tenantService.activateTenant(tenantCode);
            if (success) {
                result.put("success", true);
                result.put("message", "租户激活成功");
            } else {
                result.put("success", false);
                result.put("message", "租户不存在或激活失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "激活租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 暂停租户
     */
    @PostMapping("/{tenantCode}/suspend")
    public ResponseEntity<Map<String, Object>> suspendTenant(@PathVariable String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = tenantService.suspendTenant(tenantCode);
            if (success) {
                result.put("success", true);
                result.put("message", "租户暂停成功");
            } else {
                result.put("success", false);
                result.put("message", "租户不存在或暂停失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "暂停租户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 获取租户成员列表
     */
    @GetMapping("/{tenantCode}/members")
    public ResponseEntity<Map<String, Object>> getTenantMembers(@PathVariable String tenantCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> members = platformUserService.getTenantMembers(tenantCode);
            result.put("success", true);
            result.put("data", members);
            result.put("total", members.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取租户成员失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 添加用户到租户
     */
    @PostMapping("/{tenantCode}/members")
    public ResponseEntity<Map<String, Object>> addTenantMember(
            @PathVariable String tenantCode,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String userId = (String) request.get("userId");
            String userType = (String) request.getOrDefault("userType", "USER");
            
            if (userId == null || userId.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "用户ID不能为空");
                return ResponseEntity.badRequest().body(result);
            }
            
            boolean success = platformUserService.addUserToTenant(tenantCode, userId, userType);
            if (success) {
                result.put("success", true);
                result.put("message", "用户添加成功");
            } else {
                result.put("success", false);
                result.put("message", "用户添加失败，可能用户已经是租户成员");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "添加用户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 从租户中移除用户
     */
    @DeleteMapping("/{tenantCode}/members/{userId}")
    public ResponseEntity<Map<String, Object>> removeTenantMember(
            @PathVariable String tenantCode,
            @PathVariable String userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = platformUserService.removeUserFromTenant(tenantCode, userId);
            if (success) {
                result.put("success", true);
                result.put("message", "用户移除成功");
            } else {
                result.put("success", false);
                result.put("message", "用户移除失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "移除用户失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 更新用户在租户中的类型
     */
    @PutMapping("/{tenantCode}/members/{userId}")
    public ResponseEntity<Map<String, Object>> updateTenantMemberType(
            @PathVariable String tenantCode,
            @PathVariable String userId,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String userType = (String) request.get("userType");
            
            if (userType == null || userType.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "用户类型不能为空");
                return ResponseEntity.badRequest().body(result);
            }
            
            boolean success = platformUserService.updateUserTypeInTenant(tenantCode, userId, userType);
            if (success) {
                result.put("success", true);
                result.put("message", "用户类型更新成功");
            } else {
                result.put("success", false);
                result.put("message", "用户类型更新失败");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新用户类型失败: " + e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}

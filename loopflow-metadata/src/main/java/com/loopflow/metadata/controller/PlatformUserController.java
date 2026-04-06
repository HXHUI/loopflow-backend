package com.loopflow.metadata.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.loopflow.metadata.entity.PlatformUser;
import com.loopflow.metadata.entity.TenantMember;
import com.loopflow.metadata.service.PlatformUserService;
import com.loopflow.metadata.service.TenantMemberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台用户控制器
 */
@RestController
@RequestMapping("/api/platform")
public class PlatformUserController {

    @Autowired
    private PlatformUserService platformUserService;
    
    @Autowired
    private TenantMemberService tenantMemberService;

    /**
     * 获取用户列表
     */
    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        
        Page<PlatformUser> userPage = new Page<>(page, size);
        QueryWrapper<PlatformUser> queryWrapper = new QueryWrapper<>();
        
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.like("username", keyword)
                       .or()
                       .like("real_name", keyword)
                       .or()
                       .like("email", keyword);
        }
        
        queryWrapper.eq("status", "ACTIVE");
        queryWrapper.orderByDesc("created_at");
        
        Page<PlatformUser> result = platformUserService.page(userPage, queryWrapper);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", result.getRecords());
        response.put("total", result.getTotal());
        response.put("page", result.getCurrent());
        response.put("size", result.getSize());
        
        return ResponseEntity.ok(response);
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> getUserById(@PathVariable String id) {
        PlatformUser user = platformUserService.getById(id);
        
        Map<String, Object> response = new HashMap<>();
        if (user != null) {
            response.put("success", true);
            response.put("data", user);
        } else {
            response.put("success", false);
            response.put("message", "用户不存在");
        }
        
        return ResponseEntity.ok(response);
    }

    /**
     * 创建用户
     */
    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(@RequestBody PlatformUser user) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 检查用户名是否已存在
            PlatformUser existingUser = platformUserService.findByUsername(user.getUsername());
            if (existingUser != null) {
                response.put("success", false);
                response.put("message", "用户名已存在");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 设置默认值
            user.setStatus("ACTIVE");
            user.setCreatedAt(java.time.LocalDateTime.now());
            user.setUpdatedAt(java.time.LocalDateTime.now());
            
            boolean saved = platformUserService.save(user);
            if (saved) {
                response.put("success", true);
                response.put("data", user);
                response.put("message", "用户创建成功");
            } else {
                response.put("success", false);
                response.put("message", "用户创建失败");
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "创建用户时发生错误: " + e.getMessage());
        }
        
        return ResponseEntity.ok(response);
    }

    /**
     * 更新用户
     */
    @PutMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> updateUser(@PathVariable String id, @RequestBody PlatformUser user) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            user.setId(id);
            user.setUpdatedAt(java.time.LocalDateTime.now());
            
            boolean updated = platformUserService.updateById(user);
            if (updated) {
                response.put("success", true);
                response.put("data", user);
                response.put("message", "用户更新成功");
            } else {
                response.put("success", false);
                response.put("message", "用户更新失败");
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "更新用户时发生错误: " + e.getMessage());
        }
        
        return ResponseEntity.ok(response);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> deleteUser(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            boolean deleted = platformUserService.removeById(id);
            if (deleted) {
                response.put("success", true);
                response.put("message", "用户删除成功");
            } else {
                response.put("success", false);
                response.put("message", "用户删除失败");
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "删除用户时发生错误: " + e.getMessage());
        }
        
        return ResponseEntity.ok(response);
    }

    /**
     * 获取用户的租户信息
     */
    @GetMapping("/users/{id}/tenants")
    public ResponseEntity<Map<String, Object>> getUserTenants(@PathVariable String id) {
        QueryWrapper<TenantMember> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", id);
        queryWrapper.eq("status", "ACTIVE");
        
        List<TenantMember> tenantMembers = tenantMemberService.list(queryWrapper);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", tenantMembers);
        response.put("count", tenantMembers.size());
        
        return ResponseEntity.ok(response);
    }
}

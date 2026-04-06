package com.loopflow.metadata.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.loopflow.metadata.entity.ObjectDefinition;
import com.loopflow.metadata.mapper.ObjectDefinitionMapper;
import com.loopflow.metadata.service.ObjectDefinitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 元数据管理API控制器
 */
@RestController
@RequestMapping("/api/v1/metadata")
public class MetadataController {
    
    @Autowired
    private ObjectDefinitionService objectDefinitionService;
    
    @Autowired
    private ObjectDefinitionMapper objectDefinitionMapper;
    
    /**
     * 创建对象定义
     */
    @PostMapping("/objects")
    public ResponseEntity<Map<String, Object>> createObjectDefinition(@RequestBody ObjectDefinition objectDefinition) {
        try {
            ObjectDefinition created = objectDefinitionService.createObjectDefinition(objectDefinition);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "对象定义创建成功");
            result.put("data", created);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "创建对象定义失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 获取对象定义列表（支持分页、排序、筛选）
     */
    @GetMapping("/objects")
    public Map<String, Object> listObjects(
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(value = "sortBy", required = false, defaultValue = "created_at") String sortBy,
            @RequestParam(value = "order", required = false, defaultValue = "desc") String order,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status
    ) {
        try {
            int pageNum = page != null && page > 0 ? page : 1;
            int pageSize = size != null && size > 0 ? size : 10;
            
            QueryWrapper<ObjectDefinition> queryWrapper = new QueryWrapper<>();
            
            // 搜索条件
            if (search != null && !search.trim().isEmpty()) {
                queryWrapper.and(wrapper -> wrapper
                    .like("code", search.trim())
                    .or()
                    .like("name", search.trim())
                );
            }
            
            // 分类筛选
            if (category != null && !category.trim().isEmpty()) {
                queryWrapper.eq("category", category.trim());
            }
            
            // 状态筛选
            if (status != null && !status.trim().isEmpty()) {
                queryWrapper.eq("status", status.trim());
            }
            
            // 排序
            String sortColumn = sortBy != null ? sortBy : "created_at";
            boolean isAsc = "asc".equalsIgnoreCase(order);
            queryWrapper.orderBy(true, isAsc, sortColumn);
            
            // 分页查询
            Page<ObjectDefinition> pageParam = new Page<>(pageNum, pageSize);
            Page<ObjectDefinition> result = objectDefinitionMapper.selectPage(pageParam, queryWrapper);
            
            Map<String, Object> resp = new HashMap<>();
            resp.put("records", result.getRecords());
            resp.put("total", result.getTotal());
            resp.put("page", pageNum);
            resp.put("size", pageSize);
            return resp;
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("records", new ArrayList<>());
            error.put("total", 0);
            error.put("page", page != null ? page : 1);
            error.put("size", size != null ? size : 10);
            error.put("error", "获取对象定义失败: " + e.getMessage());
            return error;
        }
    }
    
    /**
     * 根据ID获取对象定义
     */
    @GetMapping("/objects/{id}")
    public ResponseEntity<Map<String, Object>> getObjectDefinition(@PathVariable("id") String id) {
        try {
            ObjectDefinition object = objectDefinitionService.getObjectDefinition(id);
            Map<String, Object> result = new HashMap<>();
            if (object != null) {
                result.put("success", true);
                result.put("data", object);
            } else {
                result.put("success", false);
                result.put("message", "未找到对象定义");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取对象定义失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 根据对象编码获取对象定义
     */
    @GetMapping("/objects/by-code/{code}")
    public ResponseEntity<Map<String, Object>> getObjectDefinitionByCode(@PathVariable("code") String code) {
        try {
            ObjectDefinition object = objectDefinitionService.getObjectDefinitionByCode(code);
            Map<String, Object> result = new HashMap<>();
            if (object != null) {
                result.put("success", true);
                result.put("data", object);
            } else {
                result.put("success", false);
                result.put("message", "未找到对象定义");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取对象定义失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 更新对象定义
     */
    @PutMapping("/objects/{id}")
    public ResponseEntity<Map<String, Object>> updateObjectDefinition(@PathVariable("id") String id, @RequestBody ObjectDefinition objectDefinition) {
        try {
            objectDefinition.setId(id);
            ObjectDefinition updated = objectDefinitionService.updateObjectDefinition(objectDefinition);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "对象定义更新成功");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "更新对象定义失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 删除对象定义
     */
    @DeleteMapping("/objects/{id}")
    public ResponseEntity<Map<String, Object>> deleteObjectDefinition(@PathVariable("id") String id) {
        try {
            boolean deleted = objectDefinitionService.deleteObjectDefinition(id);
            Map<String, Object> result = new HashMap<>();
            if (deleted) {
                result.put("success", true);
                result.put("message", "对象定义删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除对象定义失败，未找到ID");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "删除对象定义失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
}

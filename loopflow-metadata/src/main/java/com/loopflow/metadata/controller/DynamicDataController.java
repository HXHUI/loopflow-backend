package com.loopflow.metadata.controller;

import com.loopflow.metadata.entity.ObjectData;
import com.loopflow.metadata.service.DynamicDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 动态数据API控制器
 */
@RestController
@RequestMapping("/api/data")
public class DynamicDataController {
    
    @Autowired
    private DynamicDataService dynamicDataService;
    
    /**
     * 创建数据
     */
    @PostMapping("/{objectCode}")
    public ResponseEntity<Map<String, Object>> createData(
            @PathVariable String objectCode, 
            @RequestBody Map<String, Object> data) {
        try {
            ObjectData created = dynamicDataService.createData(objectCode, data);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "数据创建成功");
            result.put("data", created);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "创建数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 列表查询
     */
    @GetMapping("/{objectCode}")
    public ResponseEntity<Map<String, Object>> listData(
            @PathVariable String objectCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            List<ObjectData> dataList = dynamicDataService.listData(objectCode, page, size);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("count", dataList.size());
            result.put("data", dataList);
            result.put("page", page);
            result.put("size", size);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "查询数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 获取详情
     */
    @GetMapping("/{objectCode}/{id}")
    public ResponseEntity<Map<String, Object>> getData(@PathVariable String objectCode, @PathVariable String id) {
        try {
            ObjectData data = dynamicDataService.getData(id);
            Map<String, Object> result = new HashMap<>();
            if (data != null) {
                result.put("success", true);
                result.put("data", data);
            } else {
                result.put("success", false);
                result.put("message", "未找到数据");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 更新数据
     */
    @PutMapping("/{objectCode}/{id}")
    public ResponseEntity<Map<String, Object>> updateData(
            @PathVariable String objectCode, 
            @PathVariable String id, 
            @RequestBody Map<String, Object> data) {
        try {
            ObjectData updated = dynamicDataService.updateData(id, data);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "数据更新成功");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "更新数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 删除数据
     */
    @DeleteMapping("/{objectCode}/{id}")
    public ResponseEntity<Map<String, Object>> deleteData(@PathVariable String objectCode, @PathVariable String id) {
        try {
            boolean deleted = dynamicDataService.deleteData(id);
            Map<String, Object> result = new HashMap<>();
            if (deleted) {
                result.put("success", true);
                result.put("message", "数据删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除数据失败，未找到ID");
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "删除数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
    
    /**
     * 条件查询
     */
    @PostMapping("/{objectCode}/query")
    public ResponseEntity<Map<String, Object>> queryData(
            @PathVariable String objectCode, 
            @RequestBody Map<String, Object> conditions) {
        try {
            List<ObjectData> dataList = dynamicDataService.queryData(objectCode, conditions);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("count", dataList.size());
            result.put("data", dataList);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "查询数据失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
}

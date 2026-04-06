package com.loopflow.metadata.controller;

import com.loopflow.metadata.service.ObjectListConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/metadata")
public class ObjectListConfigController {

    @Autowired
    private ObjectListConfigService service;

    @GetMapping("/objects/{objectId}/lists")
    public ResponseEntity<?> list(@PathVariable("objectId") String objectId) {
        List<Map<String, Object>> rows = service.list(objectId);
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("records", rows);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/objects/{objectId}/lists")
    public ResponseEntity<?> create(@PathVariable("objectId") String objectId, @RequestBody Map<String, Object> payload) {
        try {
            String id = service.create(objectId, payload);
            return ResponseEntity.ok(Map.of("success", true, "id", id));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PutMapping("/objects/{objectId}/lists/{listId}")
    public ResponseEntity<?> update(@PathVariable("objectId") String objectId, @PathVariable("listId") String listId, @RequestBody Map<String, Object> payload) {
        try {
            service.update(objectId, listId, payload);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @DeleteMapping("/objects/{objectId}/lists/{listId}")
    public ResponseEntity<?> delete(@PathVariable("objectId") String objectId, @PathVariable("listId") String listId) {
        service.delete(objectId, listId);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/objects/{objectId}/lists/{listId}/default")
    public ResponseEntity<?> setDefault(@PathVariable("objectId") String objectId, @PathVariable("listId") String listId) {
        service.setDefault(objectId, listId);
        return ResponseEntity.ok(Map.of("success", true));
    }
}



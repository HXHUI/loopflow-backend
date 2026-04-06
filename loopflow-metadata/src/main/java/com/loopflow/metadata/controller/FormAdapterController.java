package com.loopflow.metadata.controller;

import com.loopflow.metadata.service.FormVariableAdapterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/metadata/form")
public class FormAdapterController {

    private final FormVariableAdapterService adapterService;

    public FormAdapterController(FormVariableAdapterService adapterService) {
        this.adapterService = adapterService;
    }

    @PostMapping("/variables")
    public ResponseEntity<?> toVariables(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @RequestParam(value = "objectId", required = false) String objectId,
            @RequestParam(value = "objectCode", required = false) String objectCode,
            @RequestBody Map<String, Object> formData
    ) {
        adapterService.setSearchPath(tenantCode);
        Map<String, Object> vars = adapterService.toFlowableVariables(objectId, objectCode, formData);
        return ResponseEntity.ok(Map.of("success", true, "variables", vars));
    }
}



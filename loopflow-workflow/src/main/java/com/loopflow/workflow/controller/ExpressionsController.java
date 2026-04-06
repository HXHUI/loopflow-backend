package com.loopflow.workflow.controller;

import com.loopflow.workflow.service.ExpressionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/workflow/expressions")
public class ExpressionsController {

    private final ExpressionService expressionService;

    public ExpressionsController(ExpressionService expressionService) {
        this.expressionService = expressionService;
    }

    @PostMapping("/validate")
    public ResponseEntity<?> validate(@RequestBody ValidateRequest request) {
        ExpressionService.Result result = expressionService.validate(request.expression, request.variables);
        return ResponseEntity.ok(Map.of(
                "valid", result.valid,
                "message", result.message,
                "value", result.value
        ));
    }

    @PostMapping("/evaluate")
    public ResponseEntity<?> evaluate(@RequestBody EvaluateRequest request) {
        Object value = expressionService.evaluate(request.expression, request.variables);
        return ResponseEntity.ok(Map.of("value", value));
    }

    public static class ValidateRequest {
        public String expression;
        public Map<String, Object> variables;
    }

    public static class EvaluateRequest {
        public String expression;
        public Map<String, Object> variables;
    }
}



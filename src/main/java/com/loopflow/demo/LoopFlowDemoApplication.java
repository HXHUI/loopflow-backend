package com.loopflow.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * LoopFlow 演示服务
 * 完全独立的Spring Boot应用
 */
@SpringBootApplication
@RestController
public class LoopFlowDemoApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(LoopFlowDemoApplication.class, args);
    }
    
    @GetMapping("/")
    public String home() {
        return "🎉 LoopFlow Platform Demo Service is running!";
    }
    
    @GetMapping("/health")
    public String health() {
        return "OK";
    }
    
    @GetMapping("/api/metadata/status")
    public String status() {
        return "Metadata service is running in demo mode.";
    }
    
    @GetMapping("/api/metadata/info")
    public String info() {
        return "LoopFlow Platform - Demo Service\n" +
               "Version: 1.0.0-SNAPSHOT\n" +
               "Mode: Demo (Standalone)\n" +
               "Status: Running\n" +
               "Port: 8080\n" +
               "Features: Basic Web Service";
    }
    
    @GetMapping("/api/metadata/test")
    public String test() {
        return "✅ Test endpoint working! Service is healthy.";
    }
    
    @GetMapping("/api/metadata/features")
    public String features() {
        return "🚀 LoopFlow Platform Features:\n" +
               "- Multi-tenant Architecture\n" +
               "- Dynamic Data Model\n" +
               "- Workflow Engine\n" +
               "- Rule Engine\n" +
               "- Business-Finance Integration\n" +
               "- Tax Compliance\n" +
               "- Industry Templates";
    }
}

package com.loopflow.metadata;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.mybatis.spring.annotation.MapperScan;

/**
 * 元数据管理服务启动类 - 数据库版本
 */
@SpringBootApplication(scanBasePackages = {"com.loopflow.metadata"})
@MapperScan("com.loopflow.metadata.mapper")
@RestController
public class MetadataApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(MetadataApplication.class, args);
    }
    
    @GetMapping("/")
    public String home() {
        return "🎉 LoopFlow Metadata Service is running! (Database Version)";
    }
    
    @GetMapping("/health")
    public String health() {
        return "OK";
    }
    
    @GetMapping("/api/metadata/info")
    public String info() {
        return "LoopFlow Platform - Metadata Service\n" +
               "Version: 1.0.0-SNAPSHOT\n" +
               "Mode: Database (MySQL + MyBatis Plus)\n" +
               "Status: Running\n" +
               "Port: 8081\n" +
               "Features: Object Definition Management, Multi-tenant Support";
    }
}

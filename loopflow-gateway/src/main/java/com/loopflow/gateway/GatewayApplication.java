package com.loopflow.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * API网关服务启动类
 */
@SpringBootApplication(scanBasePackages = {"com.loopflow.gateway", "com.loopflow.common"})
@EnableDiscoveryClient
@EnableFeignClients
public class GatewayApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}

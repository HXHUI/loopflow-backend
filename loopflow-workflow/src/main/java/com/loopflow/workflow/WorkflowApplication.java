package com.loopflow.workflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 工作流引擎服务启动类
 */
@SpringBootApplication(scanBasePackages = {"com.loopflow.workflow", "com.loopflow.common"})
public class WorkflowApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(WorkflowApplication.class, args);
    }
}

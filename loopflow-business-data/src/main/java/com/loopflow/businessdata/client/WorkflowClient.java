package com.loopflow.businessdata.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 工作流服务客户端
 */
@Component
public class WorkflowClient {
    
    @Value("${workflow.service.url:http://localhost:8082}")
    private String workflowServiceUrl;
    
    private final RestTemplate restTemplate;
    
    public WorkflowClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }
    
    /**
     * 启动流程实例
     * @param definitionKey 流程定义Key
     * @param businessKey 业务主键（业务数据ID）
     * @param variables 流程变量
     * @param tenantCode 租户代码（用于设置请求头）
     * @return 流程实例ID
     */
    public String startProcessInstance(String definitionKey, String businessKey, Map<String, Object> variables, String tenantCode) {
        String url = workflowServiceUrl + "/api/v1/workflow/instances";
        System.out.println("WorkflowClient.startProcessInstance: 工作流服务URL=" + url);
        System.out.println("WorkflowClient.startProcessInstance: definitionKey=" + definitionKey + ", businessKey=" + businessKey + ", tenantCode=" + tenantCode);
        
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("definitionKey", definitionKey);
        requestBody.put("businessKey", businessKey);
        requestBody.put("variables", variables != null ? variables : new HashMap<>());
        System.out.println("WorkflowClient.startProcessInstance: 请求体 variables keys=" + (variables != null ? variables.keySet() : "null"));
        
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");
        if (tenantCode != null && !tenantCode.isEmpty()) {
            headers.set("X-Tenant-Code", tenantCode);
            System.out.println("WorkflowClient.startProcessInstance: 设置X-Tenant-Code=" + tenantCode);
        }
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
        
        try {
            System.out.println("WorkflowClient.startProcessInstance: 开始调用工作流服务");
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, request, Map.class);
            System.out.println("WorkflowClient.startProcessInstance: 响应状态码=" + response.getStatusCode());
            System.out.println("WorkflowClient.startProcessInstance: 响应体=" + response.getBody());
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                if (Boolean.TRUE.equals(body.get("success"))) {
                    String instanceId = (String) body.get("instanceId");
                    System.out.println("WorkflowClient.startProcessInstance: 流程实例启动成功, instanceId=" + instanceId);
                    return instanceId;
                } else {
                    System.err.println("WorkflowClient.startProcessInstance: 启动失败, 响应=" + body);
                    throw new RuntimeException("启动流程实例失败: " + body);
                }
            }
            throw new RuntimeException("启动流程实例失败: HTTP " + response.getStatusCode() + ", body=" + response.getBody());
        } catch (Exception e) {
            System.err.println("WorkflowClient.startProcessInstance: 调用工作流服务异常: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("调用工作流服务失败: " + e.getMessage(), e);
        }
    }
}


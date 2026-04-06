package com.loopflow.workflow.controller;

import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/workflow/definitions")
public class DefinitionsController {

    private final RepositoryService repositoryService;

    public DefinitionsController(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    @PostMapping(value = "/deploy", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<?> deploy(@RequestParam("file") MultipartFile file) throws Exception {
        String filename = file.getOriginalFilename();
        if (filename == null || filename.isEmpty()) {
            filename = "process.bpmn20.xml";
        }
        Deployment deployment = repositoryService.createDeployment()
                .addInputStream(filename, file.getInputStream())
                .deploy();
        return ResponseEntity.ok(Map.of("success", true, "deploymentId", deployment.getId()));
    }

    @PostMapping(value = "/deployText", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<?> deployText(@RequestBody String bpmnXml) {
        try {
            System.out.println("DefinitionsController.deployText: 收到 BPMN XML 部署请求");
            System.out.println("DefinitionsController.deployText: XML 长度=" + bpmnXml.length());
            // 打印前 500 个字符用于调试
            if (bpmnXml.length() > 500) {
                System.out.println("DefinitionsController.deployText: XML 前 500 字符: " + bpmnXml.substring(0, 500));
            } else {
                System.out.println("DefinitionsController.deployText: XML 内容: " + bpmnXml);
            }
            
            Deployment deployment = repositoryService.createDeployment()
                    .addBytes("process.bpmn20.xml", bpmnXml.getBytes(StandardCharsets.UTF_8))
                    .deploy();
            
            System.out.println("DefinitionsController.deployText: 部署成功, deploymentId=" + deployment.getId());
            return ResponseEntity.ok(Map.of("success", true, "deploymentId", deployment.getId()));
        } catch (org.flowable.bpmn.exceptions.XMLException e) {
            System.err.println("DefinitionsController.deployText: BPMN XML 格式错误: " + e.getMessage());
            e.printStackTrace();
            // 提取更友好的错误信息
            String errorMessage = e.getMessage();
            Throwable cause = e.getCause();
            while (cause != null && errorMessage != null && !errorMessage.contains("ParseError")) {
                String causeMsg = cause.getMessage();
                if (causeMsg != null && causeMsg.contains("ParseError")) {
                    errorMessage = causeMsg;
                    break;
                }
                cause = cause.getCause();
            }
            return ResponseEntity.status(400).body(Map.of(
                "success", false,
                "message", "BPMN XML 格式错误: " + (errorMessage != null ? errorMessage : e.getMessage()),
                "error", "XMLException"
            ));
        } catch (Exception e) {
            System.err.println("DefinitionsController.deployText: 部署失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "部署流程定义失败: " + e.getMessage(),
                "error", e.getClass().getSimpleName()
            ));
        }
    }

    @GetMapping
    public ResponseEntity<?> list() {
        List<ProcessDefinition> defs = repositoryService.createProcessDefinitionQuery()
                .latestVersion()
                .list();
        List<Map<String, Object>> records = defs.stream().map(d -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", d.getId());
            m.put("key", d.getKey());
            m.put("name", d.getName());
            m.put("version", d.getVersion());
            m.put("deploymentId", d.getDeploymentId());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(Map.of("records", records, "total", records.size()));
    }

    @GetMapping(value = "/{definitionKey}/xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<?> getXmlByKey(@PathVariable("definitionKey") String definitionKey) throws Exception {
        ProcessDefinition def = repositoryService.createProcessDefinitionQuery()
                .latestVersion()
                .processDefinitionKey(definitionKey)
                .singleResult();
        if (def == null) {
            return ResponseEntity.status(404).body("<error>definition not found</error>");
        }
        try (java.io.InputStream in = repositoryService.getResourceAsStream(def.getDeploymentId(), def.getResourceName())) {
            byte[] bytes = in.readAllBytes();
            return ResponseEntity.ok(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        }
    }
}



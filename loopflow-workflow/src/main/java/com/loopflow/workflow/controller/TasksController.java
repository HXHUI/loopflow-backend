package com.loopflow.workflow.controller;

import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/workflow/tasks")
public class TasksController {

	private final TaskService taskService;
	private final RuntimeService runtimeService;

	@Value("${services.business-data.base-url:http://localhost:8081}")
	private String businessDataBaseUrl;

	public TasksController(TaskService taskService, RuntimeService runtimeService) {
		this.taskService = taskService;
		this.runtimeService = runtimeService;
	}

	@GetMapping
	public ResponseEntity<?> listMyTasks(@RequestHeader(value = "Authorization", required = false) String authorization,
	                                     @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
	                                     @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
	                                     @RequestParam(value = "page", required = false, defaultValue = "1") int page,
	                                     @RequestParam(value = "size", required = false, defaultValue = "10") int size,
	                                     @RequestParam(value = "processKey", required = false) String processKey) {
		String userId = resolveUserId(authorization, userIdHeader);
		if (userId == null || userId.isBlank()) {
			return ResponseEntity.status(401).body(Map.of(
				"success", false,
				"message", "无法获取当前用户ID，请检查 Authorization 或 X-User-Id"
			));
		}

		int pageIndex = Math.max(page, 1);
		int pageSize = Math.max(size, 1);
		int firstResult = (pageIndex - 1) * pageSize;

		var query = taskService.createTaskQuery().taskAssignee(userId);
		if (processKey != null && !processKey.isBlank()) {
			query = query.processDefinitionKey(processKey);
		}

		long total = query.count();
		List<Task> tasks = query.orderByTaskCreateTime().desc().listPage(firstResult, pageSize);

		List<Map<String, Object>> records = tasks.stream().map(t -> {
			Map<String, Object> m = new HashMap<>();
			m.put("taskId", t.getId());
			m.put("name", t.getName());
			m.put("createTime", t.getCreateTime());
			m.put("processDefinitionId", t.getProcessDefinitionId());
			m.put("processInstanceId", t.getProcessInstanceId());
			try {
				Map<String, Object> vars = runtimeService.getVariables(t.getExecutionId());
				if (vars != null) {
					if (vars.containsKey("businessKey")) m.put("businessKey", vars.get("businessKey"));
					if (vars.containsKey("objectCode")) m.put("objectCode", vars.get("objectCode"));
				}
			} catch (Exception ignored) {
			}
			return m;
		}).collect(Collectors.toList());

		return ResponseEntity.ok(Map.of(
			"success", true,
			"total", total,
			"page", pageIndex,
			"size", pageSize,
			"records", records
		));
	}

	@GetMapping("/{taskId}")
	public ResponseEntity<?> taskDetail(@PathVariable("taskId") String taskId,
	                                    @RequestHeader(value = "Authorization", required = false) String authorization,
	                                    @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
	                                    @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode) {
		Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
		if (task == null) {
			return ResponseEntity.status(404).body(Map.of("success", false, "message", "任务不存在"));
		}
		Map<String, Object> detail = new HashMap<>();
		detail.put("taskId", task.getId());
		detail.put("name", task.getName());
		detail.put("assignee", task.getAssignee());
		detail.put("createTime", task.getCreateTime());
		detail.put("processDefinitionId", task.getProcessDefinitionId());
		detail.put("processInstanceId", task.getProcessInstanceId());
		String businessKey = null;
		String objectCode = null;
		try {
			Map<String, Object> vars = runtimeService.getVariables(task.getExecutionId());
			if (vars != null) {
				detail.put("variables", vars);
				if (vars.containsKey("businessKey")) { businessKey = String.valueOf(vars.get("businessKey")); detail.put("businessKey", businessKey); }
				if (vars.containsKey("objectCode")) { objectCode = String.valueOf(vars.get("objectCode")); detail.put("objectCode", objectCode); }
			}
		} catch (Exception ignored) {
		}

		// 联动业务数据摘要
		if (businessKey != null && !businessKey.isBlank() && objectCode != null && !objectCode.isBlank()) {
			try {
				String url = businessDataBaseUrl + "/api/v1/data/" + objectCode + "/" + businessKey;
				HttpHeaders headers = new HttpHeaders();
				if (authorization != null) headers.set("Authorization", authorization);
				if (tenantCode != null) headers.set("X-Tenant-Code", tenantCode);
				java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
						.connectTimeout(Duration.ofSeconds(3))
						.build();
				java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
						.uri(URI.create(url))
						.timeout(Duration.ofSeconds(5))
						.header("Accept", "application/json")
						.header("X-Tenant-Code", tenantCode == null ? "" : tenantCode)
						.header("Authorization", authorization == null ? "" : authorization)
						.GET()
						.build();
				java.net.http.HttpResponse<String> resp = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
				if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
					detail.put("business", resp.body());
				} else {
					detail.put("business_error", "fetch_failed:" + resp.statusCode());
				}
			} catch (Exception e) {
				detail.put("business_error", e.getClass().getSimpleName() + ":" + e.getMessage());
			}
		}
		return ResponseEntity.ok(Map.of("success", true, "data", detail));
	}

	@PostMapping(value = "/{taskId}/complete", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> complete(@PathVariable("taskId") String taskId,
	                                  @RequestHeader(value = "Authorization", required = false) String authorization,
	                                  @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
	                                  @RequestBody Map<String, Object> body) {
		Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
		if (task == null) {
			return ResponseEntity.status(404).body(Map.of("success", false, "message", "任务不存在"));
		}
		String userId = resolveUserId(authorization, userIdHeader);
		if (userId == null || userId.isBlank()) {
			return ResponseEntity.status(401).body(Map.of(
				"success", false,
				"message", "无法获取当前用户ID，请检查 Authorization 或 X-User-Id"
			));
		}

		String outcome = body != null ? (String) body.get("outcome") : null;
		if (outcome == null || outcome.isBlank()) outcome = "approve";
		@SuppressWarnings("unchecked")
		Map<String, Object> variables = body != null && body.get("variables") instanceof Map ? (Map<String, Object>) body.get("variables") : new HashMap<>();
		variables.put("outcome", outcome);

		try {
			String comment = body != null ? (String) body.get("comment") : null;
			if (comment != null && !comment.isBlank()) {
				try {
					// taskService.addComment(taskId, task.getProcessInstanceId(), comment);
				} catch (Exception ignored) {
				}
			}
			taskService.complete(taskId, variables);
			return ResponseEntity.ok(Map.of("success", true));
		} catch (Exception e) {
			return ResponseEntity.status(500).body(Map.of(
				"success", false,
				"message", "办理失败: " + e.getMessage()
			));
		}
	}

	private String resolveUserId(String authorization, String userIdHeader) {
		if (userIdHeader != null && !userIdHeader.isBlank()) {
			return userIdHeader.trim();
		}
		if (authorization != null && authorization.toLowerCase().startsWith("bearer ")) {
			String token = authorization.substring(7).trim();
			try {
				String[] parts = token.split("\\.");
				if (parts.length >= 2) {
					byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
					String json = new String(decoded, StandardCharsets.UTF_8);
					String id = tryExtractJsonString(json, "userId");
					if (id == null) id = tryExtractJsonString(json, "uid");
					if (id == null) id = tryExtractJsonString(json, "sub");
					return (id != null && !id.isBlank()) ? id : null;
				}
			} catch (Exception ignored) {
			}
		}
		return null;
	}

	private String tryExtractJsonString(String json, String key) {
		String pattern = "\"" + key + "\"";
		int idx = json.indexOf(pattern);
		if (idx < 0) return null;
		int colon = json.indexOf(':', idx);
		if (colon < 0) return null;
		int firstQuote = json.indexOf('"', colon + 1);
		if (firstQuote < 0) return null;
		int secondQuote = json.indexOf('"', firstQuote + 1);
		if (secondQuote < 0) return null;
		return json.substring(firstQuote + 1, secondQuote);
	}
}



package com.loopflow.workflow.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * 候选人规则解析服务
 */
@Service
public class AssigneeResolverService {

    /**
     * 解析候选人规则，返回用户ID列表
     *
     * @param candidateRuleJson 候选人规则JSON字符串
     * @param context 上下文变量（如流程变量、发起人信息等）
     * @return 用户ID列表
     */
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate;
    private final String tenantBaseUrl;

    public AssigneeResolverService(RestTemplate restTemplate, @Value("${tenant.base-url:http://localhost:8084}") String tenantBaseUrl) {
        this.restTemplate = restTemplate;
        this.tenantBaseUrl = tenantBaseUrl;
    }

    public List<String> resolve(String candidateRuleJson, Map<String, Object> context) {
        if (candidateRuleJson == null || candidateRuleJson.trim().isEmpty()) {
            return Collections.emptyList();
        }

        try {
            Map<String, Object> rule = objectMapper.readValue(candidateRuleJson, new TypeReference<Map<String, Object>>() {});
            String type = asString(rule.get("type"));
            if (type == null) {
                return Collections.emptyList();
            }

            return switch (type.toUpperCase()) {
                case "ROLE" -> resolveByRole(rule, context);
                case "ORG" -> resolveByOrg(rule, context);
                case "POSITION" -> resolveByPosition(rule, context);
                case "FIELD" -> resolveByField(rule, context);
                case "SUPERIOR" -> resolveBySuperior(rule, context);
                case "SCRIPT" -> resolveByScript(rule, context);
                case "STATIC" -> resolveByStatic(rule, context);
                default -> Collections.emptyList();
            };
        } catch (Exception e) {
            // 日志记录错误
            return Collections.emptyList();
        }
    }

    private List<String> resolveByRole(Map<String, Object> rule, Map<String, Object> context) {
        List<String> roleIds = asStringList(rule.get("roleIds"));
        if (roleIds == null || roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 兼容：roleIds 取第一个作为 roleCode
        if (roleIds == null || roleIds.isEmpty()) return Collections.emptyList();
        String roleCode = roleIds.get(0);
        String tenantCode = asString(rule.get("tenantCode"));
        if (tenantCode == null && context != null) tenantCode = asString(context.get("tenantCode"));
        if (tenantCode == null) return Collections.emptyList();
        String url = tenantBaseUrl + "/tenant-api/users/byRole?tenantCode=" + encode(tenantCode) + "&roleCode=" + encode(roleCode);
        try {
            Map resp = restTemplate.getForObject(url, Map.class);
            return extractUserIds(resp);
        } catch (Exception e) { return Collections.emptyList(); }
    }

    private List<String> resolveByOrg(Map<String, Object> rule, Map<String, Object> context) {
        List<String> orgIds = asStringList(rule.get("orgIds"));
        if (orgIds == null || orgIds.isEmpty()) {
            return Collections.emptyList();
        }
        if (orgIds == null || orgIds.isEmpty()) return Collections.emptyList();
        String deptId = orgIds.get(0);
        String tenantCode = asString(rule.get("tenantCode"));
        if (tenantCode == null && context != null) tenantCode = asString(context.get("tenantCode"));
        if (tenantCode == null) return Collections.emptyList();
        String url = tenantBaseUrl + "/tenant-api/users/byDept?tenantCode=" + encode(tenantCode) + "&deptId=" + encode(deptId) + "&includeChildren=true";
        try { Map resp = restTemplate.getForObject(url, Map.class); return extractUserIds(resp);} catch (Exception e){return Collections.emptyList();}
    }

    private List<String> resolveByPosition(Map<String, Object> rule, Map<String, Object> context) {
        List<String> positionIds = asStringList(rule.get("positionIds"));
        if (positionIds == null || positionIds.isEmpty()) {
            return Collections.emptyList();
        }
        // TODO: 调用用户服务API，根据岗位ID获取用户列表
        // 示例：return userService.getUsersByPositionIds(positionIds);
        return Collections.emptyList();
    }

    private List<String> resolveByField(Map<String, Object> rule, Map<String, Object> context) {
        String fieldCode = asString(rule.get("fieldCode"));
        if (fieldCode == null || context == null) {
            return Collections.emptyList();
        }
        Object value = context.get(fieldCode);
        if (value == null) {
            return Collections.emptyList();
        }
        // 支持单个用户ID或用户ID数组
        if (value instanceof String) {
            return Collections.singletonList((String) value);
        } else if (value instanceof List) {
            List<?> list = (List<?>) value;
            List<String> userIds = new ArrayList<>();
            for (Object item : list) {
                if (item != null) {
                    userIds.add(item.toString());
                }
            }
            return userIds;
        }
        return Collections.emptyList();
    }

    private List<String> resolveBySuperior(Map<String, Object> rule, Map<String, Object> context) {
        String initiator = (String) context.get("initiator");
        if (initiator == null) {
            return Collections.emptyList();
        }
        String superiorType = asString(rule.get("superiorType"));
        if ("DIRECT".equals(superiorType)) {
            // DIRECT 等价 level=1
            String tenantCode = context != null ? asString(context.get("tenantCode")) : null;
            if (tenantCode == null) return Collections.emptyList();
            String url = tenantBaseUrl + "/tenant-api/users/superior?tenantCode=" + encode(tenantCode) + "&userId=" + encode(initiator) + "&level=1";
            try { Map resp = restTemplate.getForObject(url, Map.class); return extractUserIds(resp);} catch (Exception e){return Collections.emptyList();}
        } else if ("LEVEL".equals(superiorType)) {
            Integer level = asInteger(rule.get("level"));
            if (level == null || level <= 0) {
                return Collections.emptyList();
            }
            String tenantCode = context != null ? asString(context.get("tenantCode")) : null;
            if (tenantCode == null) return Collections.emptyList();
            String url = tenantBaseUrl + "/tenant-api/users/superior?tenantCode=" + encode(tenantCode) + "&userId=" + encode(initiator) + "&level=" + level;
            try { Map resp = restTemplate.getForObject(url, Map.class); return extractUserIds(resp);} catch (Exception e){return Collections.emptyList();}
        }
        return Collections.emptyList();
    }

    private List<String> resolveByScript(Map<String, Object> rule, Map<String, Object> context) {
        String script = asString(rule.get("script"));
        if (script == null || script.trim().isEmpty()) {
            return Collections.emptyList();
        }
        // TODO: 使用 ExpressionService 执行脚本表达式
        // 示例：Object result = expressionService.evaluate(script, context);
        // 如果结果是 List<String>，直接返回；如果是 String，包装成 List
        return Collections.emptyList();
    }

    private List<String> resolveByStatic(Map<String, Object> rule, Map<String, Object> context) {
        List<String> userIds = asStringList(rule.get("staticUserIds"));
        return userIds != null ? new ArrayList<>(userIds) : Collections.emptyList();
    }

    private static String asString(Object v) {
        return v == null ? null : v.toString();
    }

    @SuppressWarnings("unchecked")
    private static List<String> asStringList(Object v) {
        if (v == null) return null;
        if (v instanceof List<?>) {
            List<?> src = (List<?>) v;
            List<String> out = new ArrayList<>();
            for (Object o : src) if (o != null) out.add(o.toString());
            return out;
        }
        if (v instanceof String s) {
            return Collections.singletonList(s);
        }
        return null;
    }

    private static Integer asInteger(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(v.toString()); } catch (Exception e) { return null; }
    }

    @SuppressWarnings("unchecked")
    private static List<String> extractUserIds(Map resp) {
        if (resp == null) return Collections.emptyList();
        Object records = resp.get("records");
        if (!(records instanceof List<?> list)) return Collections.emptyList();
        List<String> ids = new ArrayList<>();
        for (Object o : list) {
            if (o instanceof Map m) {
                Object id = m.get("id");
                if (id != null) ids.add(id.toString());
            }
        }
        return ids;
    }

    private static String encode(String v) {
        try { return java.net.URLEncoder.encode(v, java.nio.charset.StandardCharsets.UTF_8.name()); } catch (Exception e) { return v; }
    }
}


package com.loopflow.workflow.interceptor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class TenantInterceptor implements HandlerInterceptor {

    private final JdbcTemplate jdbcTemplate;

    public TenantInterceptor(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String tenantCode = request.getHeader("X-Tenant-Code");
        if (tenantCode == null || tenantCode.isEmpty()) {
            tenantCode = request.getParameter("tenantCode");
        }
        if (tenantCode != null && !tenantCode.isEmpty()) {
            try {
                jdbcTemplate.execute("SET search_path TO " + tenantCode + ", public");
            } catch (Exception ignored) {}
        }
        return true;
    }
}



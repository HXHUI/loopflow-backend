package com.loopflow.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 租户路由过滤器
 * 实现租户路由功能
 */
@Component
public class TenantRoutingFilter implements GlobalFilter, Ordered {
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // 从请求头或路径中提取租户信息
        String tenantId = extractTenantId(request);
        
        if (tenantId != null) {
            // 添加租户上下文到请求头
            ServerHttpRequest modifiedRequest = request.mutate()
                    .header("X-Tenant-ID", tenantId)
                    .header("X-Tenant-Schema", "tenant_" + tenantId)
                    .build();
            
            System.out.println(String.format("[TENANT_ROUTING] Routing request for tenant: %s", tenantId));
            
            return chain.filter(exchange.mutate().request(modifiedRequest).build());
        }
        
        return chain.filter(exchange);
    }
    
    private String extractTenantId(ServerHttpRequest request) {
        // 从请求头中获取租户ID
        String tenantId = request.getHeaders().getFirst("X-Tenant-ID");
        if (tenantId != null) {
            return tenantId;
        }
        
        // 从路径中提取租户ID（例如：/api/v1/tenant/{tenantId}/...）
        String path = request.getURI().getPath();
        if (path.contains("/tenant/")) {
            String[] parts = path.split("/tenant/");
            if (parts.length > 1) {
                String[] tenantParts = parts[1].split("/");
                if (tenantParts.length > 0) {
                    return tenantParts[0];
                }
            }
        }
        
        return null;
    }
    
    @Override
    public int getOrder() {
        return -100;
    }
}

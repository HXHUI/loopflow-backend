package com.loopflow.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 安全过滤器
 * 实现统一认证和权限验证
 */
@Component
public class SecurityFilter implements GlobalFilter, Ordered {
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        
        // 跳过认证的路径
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }
        
        // 检查认证头
        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            response.getHeaders().add("WWW-Authenticate", "Bearer");
            
            System.out.println(String.format("[SECURITY] Unauthorized access to %s", path));
            return response.setComplete();
        }
        
        // 简单的token验证（实际项目中应该调用认证服务）
        String token = authHeader.substring(7);
        if (!isValidToken(token)) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            
            System.out.println(String.format("[SECURITY] Invalid token for %s", path));
            return response.setComplete();
        }
        
        // 添加用户信息到请求头
        ServerHttpRequest modifiedRequest = request.mutate()
                .header("X-User-ID", extractUserIdFromToken(token))
                .header("X-Tenant-ID", extractTenantIdFromToken(token))
                .build();
        
        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }
    
    private boolean isPublicPath(String path) {
        return path.startsWith("/api/v1/tenant/register") ||
               path.startsWith("/api/v1/identity/login") ||
               path.startsWith("/health") ||
               path.startsWith("/actuator");
    }
    
    private boolean isValidToken(String token) {
        // 简单的token验证逻辑（实际项目中应该调用认证服务）
        return token != null && token.length() > 10;
    }
    
    private String extractUserIdFromToken(String token) {
        // 简单的用户ID提取逻辑（实际项目中应该解析JWT token）
        return "user-" + token.hashCode();
    }
    
    private String extractTenantIdFromToken(String token) {
        // 简单的租户ID提取逻辑（实际项目中应该解析JWT token）
        return "tenant-" + Math.abs(token.hashCode() % 100);
    }
    
    @Override
    public int getOrder() {
        return -200;
    }
}

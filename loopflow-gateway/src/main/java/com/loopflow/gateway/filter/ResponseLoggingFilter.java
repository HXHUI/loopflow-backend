package com.loopflow.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 响应日志过滤器
 * 实现日志审计功能
 */
@Component
public class ResponseLoggingFilter implements GlobalFilter, Ordered {
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            ServerHttpResponse response = exchange.getResponse();
            ServerHttpRequest request = exchange.getRequest();
            
            String requestId = request.getHeaders().getFirst("X-Request-ID");
            
            // 记录响应日志
            System.out.println(String.format(
                "[RESPONSE] %s %s - Status: %s - RequestID: %s",
                request.getMethod(),
                request.getURI(),
                response.getStatusCode(),
                requestId
            ));
        }));
    }
    
    @Override
    public int getOrder() {
        return 1000;
    }
}

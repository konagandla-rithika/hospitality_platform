package com.hospitality.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Stamps every routed request with the internal token the downstream services
 * require. Any client-supplied copy is overwritten.
 */
@Component
public class InternalTokenFilter implements GlobalFilter, Ordered {

    private final String token;

    public InternalTokenFilter(@Value("${security.internal.token}") String token) {
        this.token = token;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(h -> h.set("X-Internal-Token", token))
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        // Right after JwtAuthenticationFilter (-100), still before routing.
        return -99;
    }
}

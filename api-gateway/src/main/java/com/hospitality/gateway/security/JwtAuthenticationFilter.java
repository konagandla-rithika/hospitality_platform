package com.hospitality.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Edge authentication. Runs before routing, so an unauthenticated request never
 * reaches a downstream service.
 *
 * Contract with downstream services: after this filter the request carries
 * X-User-Id, X-User-Name and X-User-Role, and those headers are trustworthy
 * because any client-supplied copy is stripped first.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    /** Paths reachable without a token. Everything else needs one. */
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/validate",
            "/actuator/**",
            "/eureka/**"
    );

    private final AntPathMatcher matcher = new AntPathMatcher();
    private final JwtValidator jwtValidator;
    private final RouteAuthorization routeAuthorization;

    public JwtAuthenticationFilter(JwtValidator jwtValidator, RouteAuthorization routeAuthorization) {
        this.jwtValidator = jwtValidator;
        this.routeAuthorization = routeAuthorization;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // CORS pre-flight carries no Authorization header by design.
        if (HttpMethod.OPTIONS.equals(method)) {
            return chain.filter(exchange);
        }
        if (isPublic(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return deny(exchange, HttpStatus.UNAUTHORIZED, "Missing or malformed Authorization header");
        }

        String token = authHeader.substring(7).trim();
        Claims claims;
        try {
            claims = jwtValidator.validate(token);
        } catch (ExpiredJwtException ex) {
            return deny(exchange, HttpStatus.UNAUTHORIZED, "Token has expired");
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Rejected token for {}: {}", path, ex.getMessage());
            return deny(exchange, HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        String username = claims.getSubject();
        String role = String.valueOf(claims.get("role"));

        if (!routeAuthorization.isAllowed(method != null ? method.name() : "GET", path, role)) {
            return deny(exchange, HttpStatus.FORBIDDEN,
                    "Role " + role + " is not permitted to call " + method + " " + path);
        }

        // Strip any inbound X-User-* header before setting the verified values,
        // otherwise a client could simply assert that it is an admin.
        ServerHttpRequest mutated = request.mutate()
                .headers(headers -> {
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Name");
                    headers.remove("X-User-Role");
                })
                .header("X-User-Id", String.valueOf(claims.get("uid")))
                .header("X-User-Name", username)
                .header("X-User-Role", role)
                .build();

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private boolean isPublic(String path) {
        return PUBLIC_PATHS.stream().anyMatch(pattern -> matcher.match(pattern, path));
    }

    private Mono<Void> deny(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase()
                + "\",\"message\":\"" + message.replace("\"", "'") + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        // Well before the routing filter, which sits at Ordered.LOWEST_PRECEDENCE.
        return -100;
    }
}

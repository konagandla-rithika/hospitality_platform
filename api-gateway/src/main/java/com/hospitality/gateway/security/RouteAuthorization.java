package com.hospitality.gateway.security;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

/**
 * Coarse-grained, route-level role rules enforced at the edge.
 * The first matching rule wins, so specific patterns are listed before general ones.
 * Fine-grained checks (for example "a guest may only see their own booking")
 * stay inside the owning service, where the data is.
 */
@Component
public class RouteAuthorization {

    private record Rule(String method, String pattern, Set<String> roles) { }

    private static final List<Rule> RULES = List.of(
            // Staff account creation
            new Rule("POST", "/api/auth/users", Set.of("ADMIN")),
            // Room catalogue changes
            new Rule("PUT", "/api/rooms/*/status", Set.of("ADMIN", "STAFF")),
            new Rule("POST", "/api/rooms", Set.of("ADMIN")),
            new Rule("PUT", "/api/rooms/**", Set.of("ADMIN")),
            new Rule("DELETE", "/api/rooms/**", Set.of("ADMIN")),
            // Stock control is back-of-house only
            new Rule("*", "/api/inventory/**", Set.of("ADMIN", "STAFF")),
            // Front-desk operations
            new Rule("POST", "/api/reservations/*/check-in", Set.of("ADMIN", "STAFF")),
            new Rule("POST", "/api/reservations/*/check-out", Set.of("ADMIN", "STAFF"))
    );

    private static final Set<String> ANY_AUTHENTICATED = Set.of("ADMIN", "STAFF", "GUEST");

    private final AntPathMatcher matcher = new AntPathMatcher();

    public boolean isAllowed(String method, String path, String role) {
        if (role == null) {
            return false;
        }
        String upperRole = role.toUpperCase(Locale.ROOT);
        for (Rule rule : RULES) {
            boolean methodMatches = "*".equals(rule.method()) || rule.method().equalsIgnoreCase(method);
            if (methodMatches && matcher.match(rule.pattern(), path)) {
                return rule.roles().contains(upperRole);
            }
        }
        return ANY_AUTHENTICATED.contains(upperRole);
    }
}

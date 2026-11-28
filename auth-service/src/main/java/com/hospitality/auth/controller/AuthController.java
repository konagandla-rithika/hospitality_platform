package com.hospitality.auth.controller;

import com.hospitality.auth.dto.AuthResponse;
import com.hospitality.auth.dto.LoginRequest;
import com.hospitality.auth.dto.RegisterRequest;
import com.hospitality.auth.dto.UserResponse;
import com.hospitality.auth.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final com.hospitality.auth.service.AuthService authService;
    private final JwtTokenProvider tokenProvider;

    public AuthController(com.hospitality.auth.service.AuthService authService,
                          JwtTokenProvider tokenProvider) {
        this.authService = authService;
        this.tokenProvider = tokenProvider;
    }

    /** Public self-service sign-up. The created account is always a GUEST. */
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, false));
    }

    /**
     * Staff/admin account creation. The gateway only lets ADMIN tokens reach this
     * path and forwards the caller's role as X-User-Role, which is re-checked here
     * so the service is not defenceless if it is ever called directly.
     */
    @PostMapping("/users")
    public ResponseEntity<UserResponse> createPrivilegedUser(
            @Valid @RequestBody RegisterRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String callerRole) {
        if (!"ADMIN".equalsIgnoreCase(callerRole)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ADMIN role required");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, true));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Introspection endpoint. The gateway verifies signatures locally, but other
     * clients (or a debugging session) can use this to check a token.
     */
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validate(
            @RequestHeader("Authorization") String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing Bearer token");
        }
        try {
            Claims claims = tokenProvider.parse(authorizationHeader.substring(7).trim());
            return ResponseEntity.ok(Map.of(
                    "valid", true,
                    "username", claims.getSubject(),
                    "role", String.valueOf(claims.get("role")),
                    "expiresAt", claims.getExpiration().toInstant().toString()));
        } catch (JwtException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }

    /** Profile of the caller, identified from the header the gateway injects. */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@RequestHeader("X-User-Name") String username) {
        return ResponseEntity.ok(authService.findByUsername(username));
    }
}

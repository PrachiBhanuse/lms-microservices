package com.lms.auth.controller;

import com.lms.security.JwtUtil;
import com.lms.security.LmsPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication (Login Portal)", description = "Provisioned-only user login and session inspection")
public class AuthController {

    private final RestTemplate restTemplate;
    private final JwtUtil jwtUtil;
    private final String userServiceUrl;
    private final String internalSecret;

    public AuthController(
            RestTemplate restTemplate,
            JwtUtil jwtUtil,
            @Value("${lms.user-service-url}") String userServiceUrl,
            @Value("${lms.internal.secret}") String internalSecret) {
        this.restTemplate = restTemplate;
        this.jwtUtil = jwtUtil;
        this.userServiceUrl = userServiceUrl;
        this.internalSecret = internalSecret;
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    @PostMapping("/login")
    @Operation(summary = "Login Portal authentication (only provisioned & active users allowed)")
    @SuppressWarnings("unchecked")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-INTERNAL-SECRET", internalSecret);

        HttpEntity<LoginRequest> entity = new HttpEntity<>(req, headers);
        try {
            ResponseEntity<Map> resp = restTemplate.postForEntity(
                    userServiceUrl + "/api/internal/auth/verify", entity, Map.class);
            Map<String, Object> user = resp.getBody();
            if (user == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication failed");
            }

            Long userId = ((Number) user.get("id")).longValue();
            String email = (String) user.get("email");
            String fullName = (String) user.get("fullName");
            String role = (String) user.get("role");
            List<String> permsList = (List<String>) user.getOrDefault("permissions", List.of());
            Set<String> perms = new HashSet<>(permsList);

            String jwt = jwtUtil.generateToken(userId, email, fullName, role, perms);
            return Map.of(
                    "token", jwt,
                    "tokenType", "Bearer",
                    "user", user
            );
        } catch (HttpClientErrorException ex) {
            throw new ResponseStatusException(ex.getStatusCode(), ex.getResponseBodyAsString());
        }
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile & permissions")
    public Map<String, Object> me(@AuthenticationPrincipal LmsPrincipal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return Map.of(
                "userId", principal.getUserId(),
                "email", principal.getEmail(),
                "fullName", principal.getFullName(),
                "role", principal.getRole(),
                "permissions", principal.getPermissions().stream().sorted().toList(),
                "authType", principal.getAuthType()
        );
    }
}

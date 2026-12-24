package com.lms.userrole.controller;

import com.lms.security.LmsPrincipal;
import com.lms.userrole.dto.UserDtos.*;
import com.lms.userrole.service.ApiTokenService;
import com.lms.userrole.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/internal")
public class InternalAuthController {

    private final UserService userService;
    private final ApiTokenService apiTokenService;
    private final String internalSecret;

    public InternalAuthController(
            UserService userService,
            ApiTokenService apiTokenService,
            @Value("${lms.internal.secret}") String internalSecret) {
        this.userService = userService;
        this.apiTokenService = apiTokenService;
        this.internalSecret = internalSecret;
    }

    @PostMapping("/auth/verify")
    public UserResponse verifyCredentials(
            @RequestHeader(value = "X-INTERNAL-SECRET", required = false) String secret,
            @Valid @RequestBody VerifyCredentialsRequest request) {
        checkSecret(secret);
        return userService.verifyCredentials(request.email(), request.password());
    }

    @PostMapping("/tokens/validate")
    public Map<String, Object> validateToken(
            @RequestHeader(value = "X-INTERNAL-SECRET", required = false) String secret,
            @RequestBody Map<String, String> body) {
        checkSecret(secret);
        String rawToken = body.get("token");
        LmsPrincipal principal = apiTokenService.validateRawToken(rawToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or revoked API token"));
        return Map.of(
                "userId", principal.getUserId(),
                "email", principal.getEmail(),
                "fullName", principal.getFullName(),
                "role", principal.getRole(),
                "permissions", principal.getPermissions()
        );
    }

    private void checkSecret(String secret) {
        if (secret == null || !secret.equals(internalSecret)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid internal service secret");
        }
    }
}

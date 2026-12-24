package com.lms.security;

import java.util.Set;

/**
 * Authenticated user or API token principal stored in Spring SecurityContext.
 */
public class LmsPrincipal {
    private final Long userId;
    private final String email;
    private final String fullName;
    private final String role;
    private final Set<String> permissions;
    private final String authType; // "JWT" or "API_TOKEN"

    public LmsPrincipal(Long userId, String email, String fullName, String role, Set<String> permissions, String authType) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.permissions = permissions;
        this.authType = authType;
    }

    public Long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public Set<String> getPermissions() { return permissions; }
    public String getAuthType() { return authType; }
}

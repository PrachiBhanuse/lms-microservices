package com.lms.security;

import java.util.Optional;

/**
 * Hook for validating X-API-TOKEN headers managed by the Admin Portal.
 */
@FunctionalInterface
public interface ApiTokenValidator {
    Optional<LmsPrincipal> validate(String rawToken);
}

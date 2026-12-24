package com.lms.userrole.dto;

import com.lms.userrole.entity.ApiTokenEntity;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public class TokenDtos {

    public record CreateTokenRequest(
            @NotBlank(message = "Token name is required") String name,
            String description,
            Integer expiresInDays
    ) {}

    public record CreateTokenResponse(
            Long id,
            String name,
            String description,
            String rawToken,
            String tokenPrefix,
            String createdBy,
            Instant expiresAt,
            Instant createdAt
    ) {}

    public record ApiTokenSummary(
            Long id,
            String name,
            String description,
            String tokenPrefix,
            String createdBy,
            boolean revoked,
            Instant expiresAt,
            Instant lastUsedAt,
            Instant createdAt
    ) {
        public static ApiTokenSummary from(ApiTokenEntity t) {
            return new ApiTokenSummary(
                    t.getId(),
                    t.getName(),
                    t.getDescription(),
                    t.getTokenPrefix(),
                    t.getCreatedBy(),
                    t.isRevoked(),
                    t.getExpiresAt(),
                    t.getLastUsedAt(),
                    t.getCreatedAt()
            );
        }
    }
}

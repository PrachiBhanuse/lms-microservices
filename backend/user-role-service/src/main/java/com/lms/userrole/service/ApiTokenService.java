package com.lms.userrole.service;

import com.lms.security.LmsPrincipal;
import com.lms.security.LmsRole;
import com.lms.userrole.dto.TokenDtos.*;
import com.lms.userrole.entity.ApiTokenEntity;
import com.lms.userrole.repository.ApiTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Service
public class ApiTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final ApiTokenRepository tokenRepository;

    public ApiTokenService(ApiTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public CreateTokenResponse createToken(CreateTokenRequest req, String createdBy) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String rawToken = "lms_tok_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String prefix = rawToken.substring(0, 14) + "...";

        ApiTokenEntity entity = new ApiTokenEntity();
        entity.setName(req.name().trim());
        entity.setDescription(req.description());
        entity.setTokenHash(sha256(rawToken));
        entity.setTokenPrefix(prefix);
        entity.setCreatedBy(createdBy);
        entity.setRevoked(false);
        if (req.expiresInDays() != null && req.expiresInDays() > 0) {
            entity.setExpiresAt(Instant.now().plus(req.expiresInDays(), ChronoUnit.DAYS));
        }

        ApiTokenEntity saved = tokenRepository.save(entity);
        return new CreateTokenResponse(
                saved.getId(),
                saved.getName(),
                saved.getDescription(),
                rawToken,
                saved.getTokenPrefix(),
                saved.getCreatedBy(),
                saved.getExpiresAt(),
                saved.getCreatedAt()
        );
    }

    public List<ApiTokenSummary> listTokens() {
        return tokenRepository.findAll().stream()
                .map(ApiTokenSummary::from)
                .toList();
    }

    @Transactional
    public ApiTokenSummary revokeToken(Long id) {
        ApiTokenEntity token = tokenRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API token not found: " + id));
        token.setRevoked(true);
        return ApiTokenSummary.from(tokenRepository.save(token));
    }

    @Transactional
    public void deleteToken(Long id) {
        if (!tokenRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "API token not found: " + id);
        }
        tokenRepository.deleteById(id);
    }

    @Transactional
    public Optional<LmsPrincipal> validateRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return Optional.empty();
        String hash = sha256(rawToken.trim());
        Optional<ApiTokenEntity> opt = tokenRepository.findByTokenHash(hash);
        if (opt.isEmpty()) return Optional.empty();

        ApiTokenEntity token = opt.get();
        if (token.isRevoked()) return Optional.empty();
        if (token.getExpiresAt() != null && token.getExpiresAt().isBefore(Instant.now())) {
            return Optional.empty();
        }

        token.setLastUsedAt(Instant.now());
        tokenRepository.save(token);

        return Optional.of(new LmsPrincipal(
                0L,
                "api-token:" + token.getName(),
                "API Token (" + token.getName() + ")",
                LmsRole.ADMIN.name(),
                LmsRole.ADMIN.getPermissions(),
                "API_TOKEN"
        ));
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash token", e);
        }
    }
}

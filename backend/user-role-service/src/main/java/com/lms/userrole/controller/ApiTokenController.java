package com.lms.userrole.controller;

import com.lms.security.LmsPrincipal;
import com.lms.userrole.dto.TokenDtos.*;
import com.lms.userrole.service.ApiTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tokens")
@Tag(name = "API Token Management (Admin Portal)", description = "Generate, list, revoke, and delete API tokens exclusively from the Admin Portal")
public class ApiTokenController {

    private final ApiTokenService tokenService;

    public ApiTokenController(ApiTokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('TOKEN_MANAGE')")
    @Operation(summary = "Generate a new API token (raw token is returned only once)")
    public CreateTokenResponse createToken(
            @Valid @RequestBody CreateTokenRequest request,
            @AuthenticationPrincipal LmsPrincipal principal) {
        String createdBy = principal != null ? principal.getEmail() : "admin";
        return tokenService.createToken(request, createdBy);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('TOKEN_MANAGE', 'AUDIT_READ')")
    @Operation(summary = "List all API tokens (masked)")
    public List<ApiTokenSummary> listTokens() {
        return tokenService.listTokens();
    }

    @PatchMapping("/{id}/revoke")
    @PreAuthorize("hasAuthority('TOKEN_MANAGE')")
    @Operation(summary = "Revoke an active API token")
    public ApiTokenSummary revokeToken(@PathVariable Long id) {
        return tokenService.revokeToken(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('TOKEN_MANAGE')")
    @Operation(summary = "Delete an API token")
    public void deleteToken(@PathVariable Long id) {
        tokenService.deleteToken(id);
    }
}

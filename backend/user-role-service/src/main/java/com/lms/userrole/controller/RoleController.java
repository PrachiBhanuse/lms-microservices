package com.lms.userrole.controller;

import com.lms.security.LmsRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roles")
@Tag(name = "Roles & Permissions", description = "Inspect available LMS roles and their provisioned permissions")
public class RoleController {

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_READ', 'ROLE_ASSIGN')")
    @Operation(summary = "Get all LMS roles and their permissions")
    public List<Map<String, Object>> getAllRoles() {
        return LmsRole.toCatalog();
    }
}

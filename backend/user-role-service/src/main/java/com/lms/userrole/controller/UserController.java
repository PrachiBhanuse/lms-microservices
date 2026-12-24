package com.lms.userrole.controller;

import com.lms.security.LmsPrincipal;
import com.lms.userrole.dto.UserDtos.*;
import com.lms.userrole.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@Tag(name = "User Provisioning & Management", description = "Admin-only APIs for provisioning, updating, searching, suspending, deleting users and assigning roles")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('USER_CREATE')")
    @Operation(summary = "Create & provision a new LMS user (Admin Portal / API Token)")
    public UserResponse createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal LmsPrincipal principal) {
        String actor = principal != null ? principal.getEmail() : "system";
        return userService.createUser(request, actor);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @Operation(summary = "Update / modify an existing user")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('USER_DELETE')")
    @Operation(summary = "Delete a user")
    public void deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USER_READ')")
    @Operation(summary = "Search & list all provisioned users")
    public Page<UserResponse> searchUsers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return userService.searchUsers(query, role, status, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_READ')")
    @Operation(summary = "Search / get a single user by ID")
    public UserResponse getUser(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @PatchMapping("/{id}/suspend")
    @PreAuthorize("hasAuthority('USER_SUSPEND')")
    @Operation(summary = "Suspend a user (blocks login portal access)")
    public UserResponse suspendUser(
            @PathVariable Long id,
            @RequestBody(required = false) SuspendUserRequest request) {
        String reason = request != null ? request.reason() : null;
        return userService.suspendUser(id, reason);
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('USER_SUSPEND')")
    @Operation(summary = "Reactivate a suspended user")
    public UserResponse activateUser(@PathVariable Long id) {
        return userService.activateUser(id);
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasAuthority('ROLE_ASSIGN')")
    @Operation(summary = "Assign a role to a user")
    public UserResponse assignRolePut(@PathVariable Long id, @Valid @RequestBody AssignRoleRequest request) {
        return userService.assignRole(id, request.role());
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('ROLE_ASSIGN')")
    @Operation(summary = "Assign a role to a user (POST alias)")
    public UserResponse assignRolePost(@PathVariable Long id, @Valid @RequestBody AssignRoleRequest request) {
        return userService.assignRole(id, request.role());
    }
}

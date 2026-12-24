package com.lms.userrole.dto;

import com.lms.security.LmsRole;
import com.lms.userrole.entity.UserEntity;
import com.lms.userrole.entity.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public class UserDtos {

    public record CreateUserRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Valid email is required") String email,
            @NotBlank(message = "Password is required") @Size(min = 6, message = "Password must be at least 6 characters") String password,
            @NotBlank(message = "Role is required") String role,
            String department
    ) {}

    public record UpdateUserRequest(
            String fullName,
            @Email(message = "Valid email is required") String email,
            @Size(min = 6, message = "Password must be at least 6 characters") String password,
            String role,
            String department
    ) {}

    public record AssignRoleRequest(
            @NotBlank(message = "Role is required") String role
    ) {}

    public record SuspendUserRequest(
            String reason
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            String role,
            List<String> permissions,
            UserStatus status,
            String department,
            String suspensionReason,
            String provisionedBy,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static UserResponse from(UserEntity u) {
            return new UserResponse(
                    u.getId(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getRole().name(),
                    u.getRole().getPermissions().stream().sorted().toList(),
                    u.getStatus(),
                    u.getDepartment(),
                    u.getSuspensionReason(),
                    u.getProvisionedBy(),
                    u.getCreatedAt(),
                    u.getUpdatedAt()
            );
        }
    }

    public record VerifyCredentialsRequest(
            @NotBlank String email,
            @NotBlank String password
    ) {}
}

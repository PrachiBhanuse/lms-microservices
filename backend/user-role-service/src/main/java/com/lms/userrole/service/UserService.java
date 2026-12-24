package com.lms.userrole.service;

import com.lms.security.LmsRole;
import com.lms.userrole.dto.UserDtos.*;
import com.lms.userrole.entity.UserEntity;
import com.lms.userrole.entity.UserStatus;
import com.lms.userrole.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest req, String provisionedBy) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User with email already exists: " + req.email());
        }
        LmsRole role = parseRole(req.role());

        UserEntity user = new UserEntity();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setDepartment(req.department());
        user.setProvisionedBy(provisionedBy);

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest req) {
        UserEntity user = findByIdOrThrow(id);

        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.email() != null && !req.email().isBlank()) {
            String normalized = req.email().trim().toLowerCase();
            if (!normalized.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(normalized)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use: " + normalized);
            }
            user.setEmail(normalized);
        }
        if (req.password() != null && !req.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        if (req.role() != null && !req.role().isBlank()) {
            user.setRole(parseRole(req.role()));
        }
        if (req.department() != null) {
            user.setDepartment(req.department());
        }

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        UserEntity user = findByIdOrThrow(id);
        userRepository.delete(user);
    }

    public UserResponse getUserById(Long id) {
        return UserResponse.from(findByIdOrThrow(id));
    }

    public Page<UserResponse> searchUsers(String query, String roleStr, String statusStr, int page, int size) {
        String normalizedQuery = (query == null) ? "" : query.trim().toLowerCase();
        LmsRole role = (roleStr != null && !roleStr.isBlank()) ? parseRole(roleStr) : null;
        UserStatus status = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                status = UserStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status: " + statusStr);
            }
        }

        final UserStatus finalStatus = status;
        Specification<UserEntity> spec = (root, cq, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (!normalizedQuery.isEmpty()) {
                String pattern = "%" + normalizedQuery + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("department"), "")), pattern)
                ));
            }
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (finalStatus != null) {
                predicates.add(cb.equal(root.get("status"), finalStatus));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        return userRepository
                .findAll(spec, PageRequest.of(page, size, Sort.by("id").ascending()))
                .map(UserResponse::from);
    }

    @Transactional
    public UserResponse suspendUser(Long id, String reason) {
        UserEntity user = findByIdOrThrow(id);
        user.setStatus(UserStatus.SUSPENDED);
        user.setSuspensionReason(reason != null && !reason.isBlank() ? reason : "Suspended by administrator");
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse activateUser(Long id) {
        UserEntity user = findByIdOrThrow(id);
        user.setStatus(UserStatus.ACTIVE);
        user.setSuspensionReason(null);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse assignRole(Long id, String roleStr) {
        UserEntity user = findByIdOrThrow(id);
        user.setRole(parseRole(roleStr));
        return UserResponse.from(userRepository.save(user));
    }

    public UserResponse verifyCredentials(String email, String rawPassword) {
        UserEntity user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Access denied: user is not provisioned in the LMS"));

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Account is suspended" + (user.getSuspensionReason() != null ? ": " + user.getSuspensionReason() : ""));
        }

        return UserResponse.from(user);
    }

    private UserEntity findByIdOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with id: " + id));
    }

    private LmsRole parseRole(String roleStr) {
        if (!LmsRole.isValid(roleStr)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role: " + roleStr);
        }
        return LmsRole.fromString(roleStr);
    }
}

package com.lms.security;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Central definition of all LMS roles and their fine-grained permissions.
 * Ensures consistent RBAC enforcement across all microservices.
 */
public enum LmsRole {
    ADMIN(
        "Full system administrator with complete control over users, roles, API tokens, and LMS content.",
        Set.of(
            "USER_CREATE", "USER_READ", "USER_UPDATE", "USER_DELETE", "USER_SUSPEND",
            "ROLE_READ", "ROLE_ASSIGN", "TOKEN_MANAGE",
            "COURSE_READ", "COURSE_CREATE", "COURSE_EDIT", "COURSE_DELETE",
            "COURSE_PUBLISH", "COURSE_MODERATE", "COURSE_ENROLL", "LEARNER_GRADE", "AUDIT_READ"
        )
    ),
    EDITOR(
        "Content editor who can view, create, and edit LMS course content, but cannot publish, delete, or manage users.",
        Set.of("COURSE_READ", "COURSE_CREATE", "COURSE_EDIT")
    ),
    VIEWER(
        "Read-only user who can browse and view LMS course content without making any changes.",
        Set.of("COURSE_READ")
    ),
    INSTRUCTOR(
        "Course instructor who can create and edit courses and grade or manage enrolled learners.",
        Set.of("COURSE_READ", "COURSE_CREATE", "COURSE_EDIT", "LEARNER_GRADE")
    ),
    MODERATOR(
        "Content moderator who can review, approve, publish, or archive courses.",
        Set.of("COURSE_READ", "COURSE_PUBLISH", "COURSE_MODERATE")
    ),
    LEARNER(
        "Enrolled student/learner who can view published courses, enroll, and track learning progress.",
        Set.of("COURSE_READ", "COURSE_ENROLL")
    ),
    AUDITOR(
        "Compliance auditor with read-only visibility into courses, user directory, roles, and audit metadata.",
        Set.of("COURSE_READ", "USER_READ", "ROLE_READ", "AUDIT_READ")
    );

    private final String description;
    private final Set<String> permissions;

    LmsRole(String description, Set<String> permissions) {
        this.description = description;
        this.permissions = permissions;
    }

    public String getDescription() {
        return description;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public static boolean isValid(String roleName) {
        if (roleName == null) return false;
        try {
            LmsRole.valueOf(roleName.trim().toUpperCase());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static LmsRole fromString(String roleName) {
        return LmsRole.valueOf(roleName.trim().toUpperCase());
    }

    public static List<Map<String, Object>> toCatalog() {
        return List.of(
            toMap(ADMIN),
            toMap(EDITOR),
            toMap(VIEWER),
            toMap(INSTRUCTOR),
            toMap(MODERATOR),
            toMap(LEARNER),
            toMap(AUDITOR)
        );
    }

    private static Map<String, Object> toMap(LmsRole role) {
        return Map.of(
            "name", role.name(),
            "description", role.getDescription(),
            "permissions", role.getPermissions().stream().sorted().toList()
        );
    }
}

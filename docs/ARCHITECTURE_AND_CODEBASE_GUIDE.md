# LMS Microservices — Complete Architecture, File-by-File, Attribute, Flow & Database Guide

This document provides a complete technical reference for every **file**, **attribute/field**, **system flow**, **Mermaid diagram**, and **database table** in the Learning Management System (LMS).

---

## 1. High-Level Microservices Architecture

```mermaid
flowchart LR
    U["User / Admin Browser (React :5173)"] -->|"HTTP/JSON + Bearer JWT"| GW["API Gateway (:8080)"]
    EXT["External Script / HR System"] -->|"HTTP/JSON + X-API-TOKEN"| GW

    GW -->|"/api/auth/**"| AUTH["auth-service (:8081)"]
    GW -->|"/api/users/**, /api/roles/**, /api/tokens/**"| URS["user-role-service (:8082)"]
    GW -->|"/api/courses/**"| CRS["course-service (:8083)"]

    AUTH -->|"POST /api/internal/auth/verify (X-INTERNAL-SECRET)"| URS
    CRS -->|"POST /api/internal/tokens/validate (X-INTERNAL-SECRET)"| URS

    URS --> UDB[("userdb (H2 / PostgreSQL)")]
    CRS --> CDB[("coursedb (H2 / PostgreSQL)")]
```

---

## 2. Database Details & Entity-Relationship Diagram

### 2.1 Database Engines & Configuration

| Service | Dev Database (Default) | Production Database (Free Tier) | Hibernate DDL |
|---|---|---|---|
| `user-role-service` | H2 File (`jdbc:h2:file:./data/userdb;MODE=PostgreSQL`) | PostgreSQL (Neon.tech) via `DATABASE_URL` | `update` |
| `course-service` | H2 File (`jdbc:h2:file:./data/coursedb;MODE=PostgreSQL`) | PostgreSQL (Neon.tech) via `DATABASE_URL` | `update` |
| `auth-service` | Stateless (no DB; delegates credential check to `user-role-service`) | Stateless | N/A |
| `api-gateway` | Stateless (routing & CORS only) | Stateless | N/A |

### 2.2 Entity-Relationship Diagram

```mermaid
erDiagram
    LMS_USERS {
        BIGINT id PK "Auto-increment"
        VARCHAR full_name "NOT NULL"
        VARCHAR email UK "NOT NULL, UNIQUE"
        VARCHAR password_hash "NOT NULL (BCrypt)"
        VARCHAR role "NOT NULL (LmsRole enum)"
        VARCHAR status "NOT NULL (ACTIVE | SUSPENDED)"
        VARCHAR department "Nullable"
        VARCHAR suspension_reason "Nullable"
        VARCHAR provisioned_by "Admin email or API token"
        TIMESTAMP created_at "NOT NULL, updatable=false"
        TIMESTAMP updated_at "Auto-updated"
    }

    LMS_API_TOKENS {
        BIGINT id PK "Auto-increment"
        VARCHAR name "NOT NULL"
        VARCHAR description "Nullable"
        VARCHAR token_hash UK "NOT NULL, UNIQUE (SHA-256)"
        VARCHAR token_prefix "NOT NULL (e.g. lms_tok_abc123...)"
        VARCHAR created_by "NOT NULL"
        BOOLEAN revoked "NOT NULL, default false"
        TIMESTAMP expires_at "Nullable"
        TIMESTAMP last_used_at "Updated on each valid call"
        TIMESTAMP created_at "NOT NULL, updatable=false"
    }

    LMS_COURSES {
        BIGINT id PK "Auto-increment"
        VARCHAR title "NOT NULL"
        VARCHAR description "Max 2000 chars"
        VARCHAR content "Max 4000 chars"
        VARCHAR category "Default General"
        VARCHAR instructor_name "Nullable"
        VARCHAR status "DRAFT | PUBLISHED | ARCHIVED"
        VARCHAR updated_by "Actor email"
        TIMESTAMP created_at "NOT NULL, updatable=false"
        TIMESTAMP updated_at "Auto-updated"
    }

    LMS_ENROLLMENTS {
        BIGINT id PK "Auto-increment"
        BIGINT course_id "NOT NULL, FK-logical to lms_courses.id"
        VARCHAR user_email "NOT NULL"
        INT progress_percent "Default 0"
        VARCHAR grade "Nullable"
        TIMESTAMP enrolled_at "NOT NULL, updatable=false"
    }

    LMS_COURSES ||--o{ LMS_ENROLLMENTS : "has enrollments (unique course_id + user_email)"
```

### 2.3 Table & Column Specifications

#### Table: `lms_users` (`userdb`)
- **Primary Key:** `id` (`BIGINT`, `GenerationType.IDENTITY`)
- **Unique Constraint:** `email` (stored lowercase, trimmed)
- **Seeded Records (`DataSeeder.java`):**
  1. `admin@lms.local` / `Admin@123` (`ADMIN`, `ACTIVE`)
  2. `editor@lms.local` / `Editor@123` (`EDITOR`, `ACTIVE`)
  3. `viewer@lms.local` / `Viewer@123` (`VIEWER`, `ACTIVE`)
  4. `instructor@lms.local` / `Instructor@123` (`INSTRUCTOR`, `ACTIVE`)
  5. `moderator@lms.local` / `Moderator@123` (`MODERATOR`, `ACTIVE`)
  6. `learner@lms.local` / `Learner@123` (`LEARNER`, `ACTIVE`)
  7. `auditor@lms.local` / `Auditor@123` (`AUDITOR`, `ACTIVE`)

#### Table: `lms_api_tokens` (`userdb`)
- **Primary Key:** `id` (`BIGINT`, `GenerationType.IDENTITY`)
- **Unique Constraint:** `token_hash` (64-char hex SHA-256 digest of the raw `lms_tok_...` token; raw token is never persisted)

#### Table: `lms_courses` (`coursedb`)
- **Primary Key:** `id` (`BIGINT`, `GenerationType.IDENTITY`)
- **Seeded Records (`CourseSeeder.java`):** 3 initial courses (2 `PUBLISHED`, 1 `DRAFT`).

#### Table: `lms_enrollments` (`coursedb`)
- **Primary Key:** `id` (`BIGINT`, `GenerationType.IDENTITY`)
- **Composite Unique Constraint:** `("courseId", "userEmail")` — prevents duplicate enrollment of the same learner in the same course.

---

## 3. Core System Flows & Sequence Diagrams

### 3.1 Login Portal Flow (Provisioned-Only Access)

```mermaid
sequenceDiagram
    actor User
    participant FE as React LoginPortal
    participant GW as API Gateway (:8080)
    participant AUTH as auth-service (:8081)
    participant URS as user-role-service (:8082)
    participant DB as userdb

    User->>FE: Enter email & password
    FE->>GW: POST /api/auth/login
    GW->>AUTH: Forward /api/auth/login
    AUTH->>URS: POST /api/internal/auth/verify (X-INTERNAL-SECRET)
    URS->>DB: SELECT * FROM lms_users WHERE LOWER(email)=?
    alt User not found
        URS-->>AUTH: 401 "user is not provisioned in the LMS"
        AUTH-->>FE: 401 Unauthorized
    else Password mismatch
        URS-->>AUTH: 401 "Invalid email or password"
        AUTH-->>FE: 401 Unauthorized
    else status == SUSPENDED
        URS-->>AUTH: 403 "Account is suspended"
        AUTH-->>FE: 403 Forbidden
    else status == ACTIVE and password matches
        URS-->>AUTH: 200 UserResponse (id, email, fullName, role, permissions)
        AUTH->>AUTH: JwtUtil.generateToken(...) (HS256)
        AUTH-->>FE: 200 { token, tokenType: "Bearer", user }
        FE->>FE: Store JWT & user in localStorage
    end
```

### 3.2 Admin User Provisioning & Role Assignment Flow

```mermaid
sequenceDiagram
    actor Admin
    participant AP as React AdminPortal
    participant GW as API Gateway (:8080)
    participant URS as user-role-service (:8082)
    participant SEC as JwtAuthenticationFilter
    participant DB as userdb

    Admin->>AP: Submit Create User / Assign Role / Suspend
    AP->>GW: POST /api/users (Bearer JWT or X-API-TOKEN)
    GW->>URS: Forward request
    URS->>SEC: Validate JWT or X-API-TOKEN
    SEC->>SEC: Load ROLE_ADMIN + USER_CREATE authority
    URS->>URS: @PreAuthorize("hasAuthority('USER_CREATE')")
    URS->>DB: Check email uniqueness, BCrypt hash password, INSERT lms_users
    DB-->>URS: Saved UserEntity
    URS-->>AP: 201 Created (UserResponse)
```

### 3.3 API Token Lifecycle & External Provisioning Flow

```mermaid
sequenceDiagram
    actor Admin
    participant AP as Admin Portal UI
    participant URS as user-role-service (:8082)
    participant EXT as External Script
    participant CRS as course-service (:8083)

    Admin->>AP: Click Generate API Token
    AP->>URS: POST /api/tokens (Bearer ADMIN JWT)
    URS->>URS: Generate 32 random bytes -> "lms_tok_..."
    URS->>URS: Store SHA-256(rawToken) in lms_api_tokens
    URS-->>AP: 201 { rawToken, tokenPrefix, ... } (shown ONCE)

    EXT->>URS: POST /api/users (Header X-API-TOKEN: lms_tok_...)
    URS->>URS: ApiTokenService.validateRawToken() -> checks hash, !revoked, !expired
    URS-->>EXT: 201 UserResponse

    EXT->>CRS: GET /api/courses (Header X-API-TOKEN: lms_tok_...)
    CRS->>URS: POST /api/internal/tokens/validate (X-INTERNAL-SECRET)
    URS-->>CRS: 200 LmsPrincipal (ROLE_ADMIN + all permissions)
    CRS-->>EXT: 200 List of courses
```

### 3.4 Role-Based Access Control (RBAC) Matrix

```mermaid
flowchart TD
    REQ["Incoming Request"] --> FILTER["JwtAuthenticationFilter"]
    FILTER -->|"Bearer JWT"| PARSE["JwtUtil.toPrincipal()"]
    FILTER -->|"X-API-TOKEN"| VALIDATE["ApiTokenValidator.validate()"]
    PARSE --> CTX["SecurityContext (ROLE + Permissions)"]
    VALIDATE --> CTX
    CTX --> PRE["@PreAuthorize('hasAuthority(...)')"]
    PRE -->|"Allowed"| CTRL["Controller Executes"]
    PRE -->|"Denied"| DENY["403 Forbidden"]
```

| Role | User & Token Management | Course Read | Course Create/Edit | Publish/Archive | Delete Course | Enroll | Grade Learners | Audit Read |
|---|---|---|---|---|---|---|---|---|
| `ADMIN` | Full CRUD + Suspend + Tokens | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| `EDITOR` | No | Yes | Yes | No | No | No | No | No |
| `VIEWER` | No | Yes | No | No | No | No | No | No |
| `INSTRUCTOR` | No | Yes | Yes | No | No | No | Yes | No |
| `MODERATOR` | No | Yes | No | Yes | No | No | No | No |
| `LEARNER` | No | Yes | No | No | No | Yes | No | No |
| `AUDITOR` | Read-only (`USER_READ`, `ROLE_READ`) | Yes | No | No | No | No | No | Yes |

---

## 4. File-by-File & Attribute-by-Attribute Reference

### 4.1 Root & Infrastructure Files

| File | Purpose | Key Attributes / Config |
|---|---|---|
| `README.md` | Project overview, architecture table, 7 roles summary | Links to API & deployment docs |
| `docker-compose.yml` | Orchestrates 4 backend containers + persistent volumes | `user_data`, `course_data`, ports `8080-8083`, `JWT_SECRET`, `INTERNAL_SECRET` |
| `backend/Dockerfile` | Multi-stage Maven + Temurin JRE 17 build | `ARG SERVICE` selects which microservice JAR to package |
| `backend/pom.xml` | Maven parent POM | `java.version=17`, `spring-boot.version=3.2.5`, `spring-cloud.version=2023.0.1`, `jjwt.version=0.12.5`, `springdoc.version=2.5.0` |

### 4.2 `backend/common-security`

| File | Class / Interface | Attributes & Methods |
|---|---|---|
| `pom.xml` | Maven module | Depends on `spring-boot-starter-security`, `jjwt-api/impl/jackson` |
| `LmsRole.java` | `enum LmsRole` | Values: `ADMIN`, `EDITOR`, `VIEWER`, `INSTRUCTOR`, `MODERATOR`, `LEARNER`, `AUDITOR`. Fields: `description` (`String`), `permissions` (`Set<String>`). Methods: `isValid()`, `fromString()`, `toCatalog()`. |
| `LmsPrincipal.java` | `class LmsPrincipal` | Fields: `userId` (`Long`), `email` (`String`), `fullName` (`String`), `role` (`String`), `permissions` (`Set<String>`), `authType` (`"JWT"` \| `"API_TOKEN"`). |
| `JwtUtil.java` | `class JwtUtil` | Fields: `secretKey` (`SecretKey`), `expirationMs` (`long`). Methods: `generateToken(...)`, `parseClaims(token)`, `toPrincipal(token)`. |
| `ApiTokenValidator.java` | `interface ApiTokenValidator` | Functional method: `Optional<LmsPrincipal> validate(String rawToken)`. |
| `JwtAuthenticationFilter.java` | `class JwtAuthenticationFilter` | Extends `OncePerRequestFilter`. Reads `Authorization: Bearer ...` or `X-API-TOKEN`, sets `UsernamePasswordAuthenticationToken` with `ROLE_<role>` + permission authorities. |

### 4.3 `backend/user-role-service` (Port `8082`)

| File | Purpose | Key Attributes / Endpoints |
|---|---|---|
| `application.yml` | Service config | `server.port=${PORT:8082}`, `spring.datasource.*`, `lms.jwt.*`, `lms.internal.secret`, `springdoc.*` |
| `UserStatus.java` | `enum UserStatus` | `ACTIVE`, `SUSPENDED` |
| `UserEntity.java` | JPA entity (`lms_users`) | `id`, `fullName`, `email`, `passwordHash`, `role`, `status`, `department`, `suspensionReason`, `provisionedBy`, `createdAt`, `updatedAt` |
| `ApiTokenEntity.java` | JPA entity (`lms_api_tokens`) | `id`, `name`, `description`, `tokenHash`, `tokenPrefix`, `createdBy`, `revoked`, `expiresAt`, `lastUsedAt`, `createdAt` |
| `UserRepository.java` | Spring Data JPA | `findByEmailIgnoreCase`, `existsByEmailIgnoreCase`, `searchUsers(query, role, status, pageable)` |
| `ApiTokenRepository.java` | Spring Data JPA | `findByTokenHash(tokenHash)` |
| `UserDtos.java` | Request/Response records | `CreateUserRequest(fullName, email, password, role, department)`, `UpdateUserRequest`, `AssignRoleRequest(role)`, `SuspendUserRequest(reason)`, `UserResponse`, `VerifyCredentialsRequest(email, password)` |
| `TokenDtos.java` | Token records | `CreateTokenRequest(name, description, expiresInDays)`, `CreateTokenResponse(..., rawToken, ...)`, `ApiTokenSummary` |
| `UserService.java` | Business logic | `createUser`, `updateUser`, `deleteUser`, `getUserById`, `searchUsers`, `suspendUser`, `activateUser`, `assignRole`, `verifyCredentials` |
| `ApiTokenService.java` | Token lifecycle | `createToken` (SHA-256 hash), `listTokens`, `revokeToken`, `deleteToken`, `validateRawToken` |
| `UserController.java` | `/api/users` REST API | `POST /`, `PUT /{id}`, `DELETE /{id}`, `GET /`, `GET /{id}`, `PATCH /{id}/suspend`, `PATCH /{id}/activate`, `PUT /{id}/role`, `POST /{id}/roles` |
| `RoleController.java` | `/api/roles` REST API | `GET /api/roles` returns `LmsRole.toCatalog()` |
| `ApiTokenController.java` | `/api/tokens` REST API | `POST /`, `GET /`, `PATCH /{id}/revoke`, `DELETE /{id}` |
| `InternalAuthController.java` | `/api/internal` REST API | `POST /auth/verify`, `POST /tokens/validate` (protected by `X-INTERNAL-SECRET`) |
| `SecurityConfig.java` | Spring Security | `BCryptPasswordEncoder`, `JwtUtil`, stateless filter chain with `JwtAuthenticationFilter` |
| `DataSeeder.java` | Startup seeder | Seeds 7 default provisioned users (one per `LmsRole`) if missing |
| `UserRoleServiceApplication.java` | Entry point | `@SpringBootApplication` main class |

### 4.4 `backend/auth-service` (Port `8081`)

| File | Purpose | Key Attributes / Endpoints |
|---|---|---|
| `application.yml` | Service config | `server.port=${PORT:8081}`, `lms.user-service-url`, `lms.jwt.*`, `lms.internal.secret` |
| `AuthServiceApplication.java` | Entry point | `@SpringBootApplication` main class |
| `SecurityConfig.java` | Spring Security | Permits `/api/auth/login`, `/actuator/**`, Swagger; authenticates `/api/auth/me` via `JwtAuthenticationFilter` |
| `AuthController.java` | `/api/auth` REST API | `LoginRequest(email, password)`, `POST /api/auth/login`, `GET /api/auth/me` |

### 4.5 `backend/course-service` (Port `8083`)

| File | Purpose | Key Attributes / Endpoints |
|---|---|---|
| `application.yml` | Service config | `server.port=${PORT:8083}`, `spring.datasource.*`, `lms.user-service-url`, `lms.jwt.*`, `lms.internal.secret` |
| `CourseEntity.java` | JPA entity (`lms_courses`) | `id`, `title`, `description`, `content`, `category`, `instructorName`, `status`, `updatedBy`, `createdAt`, `updatedAt` |
| `EnrollmentEntity.java` | JPA entity (`lms_enrollments`) | `id`, `courseId`, `userEmail`, `progressPercent`, `grade`, `enrolledAt` |
| `CourseRepository.java` | Spring Data JPA | `findByTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase` |
| `EnrollmentRepository.java` | Spring Data JPA | `findByUserEmailIgnoreCase`, `findByCourseIdAndUserEmailIgnoreCase` |
| `CourseController.java` | `/api/courses` REST API | `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/publish`, `PATCH /{id}/archive`, `DELETE /{id}`, `POST /{id}/enroll`, `GET /enrollments`, `PATCH /enrollments/{enrollmentId}/grade` |
| `SecurityConfig.java` | Spring Security | Configures `ApiTokenValidator` calling `user-role-service` `/api/internal/tokens/validate` |
| `CourseSeeder.java` | Startup seeder | Seeds 3 initial courses (`PUBLISHED` and `DRAFT`) |
| `CourseServiceApplication.java` | Entry point | `@SpringBootApplication` main class |

### 4.6 `backend/api-gateway` (Port `8080`)

| File | Purpose | Key Attributes |
|---|---|---|
| `application.yml` | Gateway routes & CORS | `globalcors` (`allowedOriginPatterns: "*"`), routes for `auth-service`, `user-role-service`, `course-service` |
| `ApiGatewayApplication.java` | Entry point | `@SpringBootApplication` main class |

### 4.7 `frontend` (React 18 + Vite 5)

| File | Purpose | Key State / Props / Functions |
|---|---|---|
| `package.json` | Dependencies & scripts | `react@^18.3.1`, `react-dom@^18.3.1`, `vite@^5.3.1`, `@vitejs/plugin-react@^4.3.0` |
| `vite.config.js` | Vite dev server config | `server.port: 5173` |
| `index.html` | HTML entry | Mounts `#root` and `/src/main.jsx` |
| `.env.example` | Environment template | `VITE_API_BASE_URL=http://localhost:8080` |
| `src/main.jsx` | React root | Renders `<App />` in `React.StrictMode` |
| `src/index.css` | Design system CSS | CSS variables (`--bg`, `--surface`, `--primary`, `--success`, `--warning`, `--danger`), `.card`, `.modal`, `.badge-*`, `table` |
| `src/api/client.js` | API client | `getStoredToken`, `setStoredSession`, `clearStoredSession`, `getStoredUser`, `api.*` methods for auth, users, roles, tokens, courses |
| `src/App.jsx` | App shell & routing | State: `user`, `activeTab`. Renders `LoginPortal` when unauthenticated; topbar + `AdminPortal` / `LmsCourses` when authenticated |
| `src/components/LoginPortal.jsx` | Provisioned-only login | State: `email`, `password`, `error`, `loading`. Includes `DEMO_ACCOUNTS` quick-fill buttons for all 7 roles |
| `src/components/AdminPortal.jsx` | Admin & Auditor UI | State: `subTab` (`users`\|`roles`\|`tokens`), `users`, `roles`, `tokens`, `query`, `roleFilter`, `statusFilter`, `showCreateModal`, `editingUser`, `viewingUser`, `newRawToken`, `userForm`, `tokenForm` |
| `src/components/LmsCourses.jsx` | Role-aware LMS UI | State: `courses`, `enrollments`, `query`, `selectedCourse`, `editingCourse`, `showCreate`, `form`. Derives permission flags (`canCreate`, `canEdit`, `canPublish`, `canModerate`, `canDelete`, `canEnroll`, `canGrade`) from `currentUser.permissions` |

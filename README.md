# LMS — Role-Based Learning Management System (Spring Boot Microservices + React)

A full-stack, role-based **Learning Management System (LMS)** built with **Java 17 / Spring Boot 3 Microservices** and a **React 18 (Vite) Frontend**.

## Architecture

| Service | Port | Responsibility |
|---|---|---|
| `api-gateway` | `8080` | Spring Cloud Gateway routing `/api/auth/**`, `/api/users/**`, `/api/roles/**`, `/api/tokens/**`, `/api/courses/**` + CORS |
| `auth-service` | `8081` | Provisioned-only Login Portal authentication (`POST /api/auth/login`, `GET /api/auth/me`) & JWT issuance |
| `user-role-service` | `8082` | User provisioning CRUD, search, suspend/activate, 7 RBAC roles, role assignment, & Admin API Token management |
| `course-service` | `8083` | Role-gated LMS courses, content editing, publishing/moderation, learner enrollments & grading |
| `frontend` (React) | `5173` | Provisioned-only Login Portal, Admin Portal (Users, Roles, API Tokens), and Role-Aware LMS Courses UI |

## Provisioned Roles & Access Control

Only **administrator-provisioned** users can log in through the Login Portal (no public self-signup). Every role enforces fine-grained permissions:

1. **ADMIN** — Full rights: provision/update/delete/suspend users, assign roles, generate/revoke API tokens, full course CRUD, publish, moderate, grade, enroll.
2. **EDITOR** — View, create, and edit course content (`COURSE_READ`, `COURSE_CREATE`, `COURSE_EDIT`). Cannot publish, delete, or manage users/tokens.
3. **VIEWER** — Read-only access (`COURSE_READ`).
4. **INSTRUCTOR** — Create/edit courses and grade/track enrolled learners (`COURSE_READ`, `COURSE_CREATE`, `COURSE_EDIT`, `LEARNER_GRADE`).
5. **MODERATOR** — Review, approve/publish, and archive courses (`COURSE_READ`, `COURSE_PUBLISH`, `COURSE_MODERATE`).
6. **LEARNER** — View courses and enroll/track progress (`COURSE_READ`, `COURSE_ENROLL`).
7. **AUDITOR** — Read-only compliance access to courses, user directory, roles, and API token metadata (`COURSE_READ`, `USER_READ`, `ROLE_READ`, `AUDIT_READ`).

## Documentation

- **[Complete API Documentation](docs/API_DOCUMENTATION.md)** — Endpoints, headers (`Bearer JWT` & `X-API-TOKEN`), JSON payloads, and cURL examples.
- **[Installation to Free Cloud Deployment Guide](docs/INSTALLATION_TO_FREE_DEPLOYMENT.md)** — Step-by-step setup from local dev to 100% free cloud hosting (Neon + Render/Koyeb + Vercel).

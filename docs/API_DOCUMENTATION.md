# LMS Microservices — Complete API Documentation

**Base URL (API Gateway):**
- Local: `http://localhost:8080`
- Production (Free Tier): `https://<your-api-gateway>.onrender.com`

**Interactive Swagger UI (per service):**
- `auth-service`: `http://localhost:8081/swagger-ui.html`
- `user-role-service`: `http://localhost:8082/swagger-ui.html`
- `course-service`: `http://localhost:8083/swagger-ui.html`

---

## Authentication Methods

1. **Login Portal JWT (`Authorization: Bearer <token>`)**
   - Obtained via `POST /api/auth/login`.
   - Only **ACTIVE, Admin-provisioned** users can log in. Suspended or unprovisioned users are rejected (`401` / `403`).
2. **Admin API Token (`X-API-TOKEN: <rawToken>`)**
   - Generated & revoked **exclusively from the Admin Portal** (`POST /api/tokens`).
   - Allows automated/external provisioning scripts to call Admin APIs without a user password.

---

## 1. Login Portal APIs (`auth-service`)

### 1.1 Login (Provisioned Users Only)
- **POST** `/api/auth/login`
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@lms.local","password":"Admin@123"}'
```
**Response (`200 OK`):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "user": {
    "id": 1,
    "fullName": "System Administrator",
    "email": "admin@lms.local",
    "role": "ADMIN",
    "permissions": ["AUDIT_READ", "COURSE_CREATE", "..."],
    "status": "ACTIVE"
  }
}
```

### 1.2 Current Authenticated User
- **GET** `/api/auth/me`
- Header: `Authorization: Bearer <JWT>`

---

## 2. User Provisioning & Management APIs (`user-role-service`)

> **Access:** `ADMIN` (JWT or `X-API-TOKEN`). `AUDITOR` has read-only access to `GET /api/users` and `GET /api/users/{id}`.

### 2.1 Create / Provision User
- **POST** `/api/users`
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -d '{
    "fullName": "Alice Editor",
    "email": "alice@lms.local",
    "password": "Password@123",
    "role": "EDITOR",
    "department": "Curriculum"
  }'
```
*(You can also pass `-H "X-API-TOKEN: lms_tok_..."` instead of `Authorization: Bearer ...`)*

### 2.2 Update / Modify User
- **PUT** `/api/users/{id}`
```bash
curl -X PUT http://localhost:8080/api/users/8 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -d '{
    "fullName": "Alice Updated",
    "department": "Engineering",
    "role": "INSTRUCTOR"
  }'
```

### 2.3 Search & List All Users
- **GET** `/api/users?query=&role=&status=&page=0&size=50`
```bash
curl "http://localhost:8080/api/users?query=alice&role=EDITOR&status=ACTIVE" \
  -H "Authorization: Bearer <ADMIN_JWT>"
```

### 2.4 Search / Get Single User by ID
- **GET** `/api/users/{id}`
```bash
curl http://localhost:8080/api/users/8 \
  -H "Authorization: Bearer <ADMIN_JWT>"
```

### 2.5 Suspend User (Blocks Login Portal Access)
- **PATCH** `/api/users/{id}/suspend`
```bash
curl -X PATCH http://localhost:8080/api/users/8/suspend \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -d '{"reason": "Temporary leave"}'
```

### 2.6 Activate Suspended User
- **PATCH** `/api/users/{id}/activate`
```bash
curl -X PATCH http://localhost:8080/api/users/8/activate \
  -H "Authorization: Bearer <ADMIN_JWT>"
```

### 2.7 Delete User
- **DELETE** `/api/users/{id}`
```bash
curl -X DELETE http://localhost:8080/api/users/8 \
  -H "Authorization: Bearer <ADMIN_JWT>"
```

---

## 3. Roles & Role Assignment APIs (`user-role-service`)

### 3.1 Get All Roles & Permissions
- **GET** `/api/roles`
```bash
curl http://localhost:8080/api/roles \
  -H "Authorization: Bearer <ADMIN_JWT>"
```

### 3.2 Assign Role to User
- **PUT** `/api/users/{id}/role` (or **POST** `/api/users/{id}/roles`)
```bash
curl -X PUT http://localhost:8080/api/users/8/role \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -d '{"role": "MODERATOR"}'
```

---

## 4. API Token Management (`user-role-service` — Admin Portal Only)

### 4.1 Generate API Token
- **POST** `/api/tokens`
```bash
curl -X POST http://localhost:8080/api/tokens \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -d '{"name":"HR Sync","description":"Automated user provisioning","expiresInDays":90}'
```
> The raw token (`lms_tok_...`) is returned **once** on creation and stored as a SHA-256 hash.

### 4.2 List API Tokens
- **GET** `/api/tokens`

### 4.3 Revoke API Token
- **PATCH** `/api/tokens/{id}/revoke`

### 4.4 Delete API Token
- **DELETE** `/api/tokens/{id}`

---

## 5. LMS Course & Content APIs (`course-service`)

| Method | Endpoint | Required Permission | Allowed Roles |
|---|---|---|---|
| `GET` | `/api/courses?query=` | `COURSE_READ` | All 7 roles |
| `GET` | `/api/courses/{id}` | `COURSE_READ` | All 7 roles |
| `POST` | `/api/courses` | `COURSE_CREATE` | `ADMIN`, `EDITOR`, `INSTRUCTOR` |
| `PUT` | `/api/courses/{id}` | `COURSE_EDIT` | `ADMIN`, `EDITOR`, `INSTRUCTOR` |
| `PATCH` | `/api/courses/{id}/publish` | `COURSE_PUBLISH` | `ADMIN`, `MODERATOR` |
| `PATCH` | `/api/courses/{id}/archive` | `COURSE_MODERATE` | `ADMIN`, `MODERATOR` |
| `DELETE` | `/api/courses/{id}` | `COURSE_DELETE` | `ADMIN` |
| `POST` | `/api/courses/{id}/enroll` | `COURSE_ENROLL` | `ADMIN`, `LEARNER` |
| `GET` | `/api/courses/enrollments` | `COURSE_READ` | All (filtered for Learners) |
| `PATCH` | `/api/courses/enrollments/{id}/grade` | `LEARNER_GRADE` | `ADMIN`, `INSTRUCTOR` |

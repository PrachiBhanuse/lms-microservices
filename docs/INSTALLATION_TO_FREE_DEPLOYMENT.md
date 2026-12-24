# Installation to 100% Free Cloud Deployment Guide

This guide walks through every step from **installing prerequisites** to **running locally** and **deploying to free cloud tiers** at \$0/month.

---

## Part 1: Local Prerequisites & Installation

1. **Java 17 (JDK 17)**
   - Download **Eclipse Temurin JDK 17** from [adoptium.net](https://adoptium.net/).
   - Verify: `java -version`
2. **Apache Maven 3.9+**
   - Windows (PowerShell): `winget install Apache.Maven` (or download binary zip from [maven.apache.org](https://maven.apache.org/download.cgi) and add `bin` to `PATH`).
   - Verify: `mvn -version`
3. **Node.js 18+ (LTS 20 recommended)**
   - Note: Vite 5 requires **Node.js 18+**. If you have an older Node (e.g., Node 10), upgrade via [nodejs.org](https://nodejs.org/) or `winget install OpenJS.NodeJS.LTS`.
   - Verify: `node -v` and `npm -v`
4. **Git** & (optional) **Docker Desktop** for containerized runs.

---

## Part 2: Running Locally (Zero External Database Needed)

By default, `user-role-service` and `course-service` use an embedded **H2 file database** (`./data/userdb`, `./data/coursedb`) so you can run everything immediately.

### Option A: Run with Maven (4 Terminals)

```bash
# Terminal 1 — Build all modules once
cd backend
mvn clean install -DskipTests

# Terminal 2 — User & Role Service (port 8082)
cd backend/user-role-service
mvn spring-boot:run

# Terminal 3 — Auth Service (port 8081)
cd backend/auth-service
mvn spring-boot:run

# Terminal 4 — Course Service (port 8083)
cd backend/course-service
mvn spring-boot:run

# Terminal 5 — API Gateway (port 8080)
cd backend/api-gateway
mvn spring-boot:run
```

### Option B: Run with Docker Compose

```bash
docker compose up --build
```

### Start the React Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```
Open **`http://localhost:5173`** in your browser.

### Seeded Provisioned Accounts (Ready to Test)
| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@lms.local` | `Admin@123` |
| `EDITOR` | `editor@lms.local` | `Editor@123` |
| `VIEWER` | `viewer@lms.local` | `Viewer@123` |
| `INSTRUCTOR` | `instructor@lms.local` | `Instructor@123` |
| `MODERATOR` | `moderator@lms.local` | `Moderator@123` |
| `LEARNER` | `learner@lms.local` | `Learner@123` |
| `AUDITOR` | `auditor@lms.local` | `Auditor@123` |

---

## Part 3: 100% Free Cloud Deployment

You can deploy the entire stack for **\$0/month** using:
- **Database:** [Neon.tech](https://neon.tech/) (Free PostgreSQL, 0.5 GB storage, always-on serverless)
- **Backend Microservices:** [Render.com](https://render.com/) (Free Web Services using Docker) or [Koyeb](https://www.koyeb.com/)
- **React Frontend:** [Vercel](https://vercel.com/) or [Netlify](https://www.netlify.com/) (Free static hosting)

### Step 1: Push Code to GitHub
```bash
git init
git add .
git commit -m "Initial LMS microservices + React app"
git branch -M main
git remote add origin https://github.com/<your-username>/lms-microservices.git
git push -u origin main
```

### Step 2: Create Free PostgreSQL Databases on Neon
1. Sign up free at [neon.tech](https://neon.tech/).
2. Create a project `lms-db` and create two databases (or two schemas): `userdb` and `coursedb`.
3. Copy the JDBC connection details:
   - `DATABASE_URL`: `jdbc:postgresql://<neon-host>/userdb?sslmode=require`
   - `DATABASE_USER`: `<neon-user>`
   - `DATABASE_PASSWORD`: `<neon-password>`
   - `DATABASE_DRIVER`: `org.postgresql.Driver`

### Step 3: Deploy Backend Microservices on Render (Free Docker Tier)
Create **4 Web Services** on [render.com](https://render.com/) connected to your GitHub repo, using **Docker** runtime and Root Directory `backend`:

1. **`lms-user-role-service`**
   - Docker Build Args / Dockerfile: `SERVICE=user-role-service`
   - Env vars: `PORT=8082`, `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, `DATABASE_DRIVER=org.postgresql.Driver`, `JWT_SECRET=<strong-32+-char-secret>`, `INTERNAL_SECRET=<strong-internal-secret>`
2. **`lms-auth-service`**
   - Docker Build Arg: `SERVICE=auth-service`
   - Env vars: `PORT=8081`, `USER_SERVICE_URL=https://lms-user-role-service.onrender.com`, `JWT_SECRET`, `INTERNAL_SECRET`
3. **`lms-course-service`**
   - Docker Build Arg: `SERVICE=course-service`
   - Env vars: `PORT=8083`, `DATABASE_URL` (pointing to `coursedb`), `DATABASE_USER`, `DATABASE_PASSWORD`, `DATABASE_DRIVER=org.postgresql.Driver`, `USER_SERVICE_URL=https://lms-user-role-service.onrender.com`, `JWT_SECRET`, `INTERNAL_SECRET`
4. **`lms-api-gateway`**
   - Docker Build Arg: `SERVICE=api-gateway`
   - Env vars: `PORT=8080`, `AUTH_SERVICE_URL=https://lms-auth-service.onrender.com`, `USER_SERVICE_URL=https://lms-user-role-service.onrender.com`, `COURSE_SERVICE_URL=https://lms-course-service.onrender.com`

### Step 4: Deploy React Frontend on Vercel (Free)
1. Go to [vercel.com](https://vercel.com/) → **Add New Project** → select your GitHub repo.
2. Set **Root Directory** to `frontend`.
3. Add Environment Variable:
   - `VITE_API_BASE_URL` = `https://lms-api-gateway.onrender.com`
4. Click **Deploy**. Your LMS Login Portal & Admin Portal will be live on HTTPS!

> **Free Tier Note:** Render free web services sleep after 15 minutes of inactivity and take ~30–50 seconds on the first cold request. You can keep them warm with a free UptimeRobot ping to `/actuator/health`.

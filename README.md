# DevTrack — Full-Stack Project & Task Management Platform

A full-stack, Jira/Trello-inspired project and task management platform built with **Java 17**, **Spring Boot 4.1.1**, **MongoDB Atlas**, **Spring Security + JWT**, **WebSockets (STOMP)**, and **React + Vite**.

- **Live Web App:** https://devtrack-frontend-pgow.onrender.com
- **Backend API & Swagger UI:** https://devtrack-wqt5.onrender.com/swagger-ui.html
- **GitHub Repository:** https://github.com/Ismit-06/DevTrack

> **Note:** The backend runs on Render's free tier and sleeps after 15 minutes of inactivity—the first request after a pause may take ~30–50 seconds to wake up.

---

## Screenshots

### 1. Sign In & Registration
![DevTrack Login Screen](docs/screenshots/login.png)

### 2. Tasks & Dashboard Analytics
![DevTrack Dashboard and Tasks](docs/screenshots/dashboard-tasks.png)

### 3. Projects & 4-Column Task Board
![DevTrack Project Task Board](docs/screenshots/task-board.png)

### 4. Real-Time 1-on-1 WebSocket Chat
![DevTrack Live Chat](docs/screenshots/live-chat.png)

---

## Architecture

```mermaid
flowchart LR
    UI["React + Vite Frontend\n(Render Static Site / Nginx)"] -->|REST + JWT Bearer| API["Spring Boot 4.1.1 API\n(Docker on Render)"]
    UI <-->|STOMP over WebSocket /ws| WS["WebSocket Message Broker\n(ChatController)"]
    API --> SEC["Spring Security + JwtAuthFilter\n(Stateless RBAC)"]
    SEC --> CTRL["Controllers\n(Auth, Task, Project, Comment, Dashboard, Notification, User)"]
    CTRL --> SVC["Services\n(Business Logic & Ownership Checks)"]
    SVC --> REPO["Spring Data MongoDB Repositories"]
    REPO --> DB[("MongoDB Atlas")]
```

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 17, Spring Boot 4.1.1, Spring Web, Spring Security, JWT (`jjwt 0.12.6`), BCrypt, Spring Data MongoDB, Spring WebSocket (STOMP), Jakarta Bean Validation, SpringDoc OpenAPI 3 (`3.3.0`) |
| **Frontend** | React 19, Vite 8, `@stomp/stompjs` |
| **Database** | MongoDB / MongoDB Atlas |
| **Testing** | JUnit 5, Mockito, Spring MockMvc, `oxlint` |
| **DevOps & Hosting** | Docker (multi-stage builds), Docker Compose, Nginx, Render (`render.yaml`) |

---

## Key Features

### 1. Authentication, Profiles & Role-Based Access Control (RBAC)
- Stateless **JWT** authentication (`HEADER.PAYLOAD.SIGNATURE` signed with HMAC-SHA256) and **BCrypt** password hashing.
- 4 roles (`ADMIN`, `PROJECT_MANAGER`, `DEVELOPER`, `VIEWER`):
  - `VIEWER` accounts are blocked from write operations (`POST`, `PUT`, `PATCH`, `DELETE`) via `@PreAuthorize("!hasRole('VIEWER')")`.
  - `ADMIN` users can manage user roles via `PATCH /api/v1/users/{username}/role`.
- User profile management (`GET/PUT /api/v1/users/me`) and secure password updates (`PUT /api/v1/users/me/password`).

### 2. Advanced Task Management
- Full CRUD scoped to the task owner, assignee, or project members.
- Priorities (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), statuses (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`), due dates (`LocalDate`), labels, subtasks, and estimated/actual hours.
- Filtering (`?completed=`, `?status=`, `?priority=`), pagination & sorting (`/paginated`), keyword search (`/search/paginated`), assigned tasks (`/assigned`), and **CSV export** (`/export/csv`).

### 3. Projects & 4-Column Task Board
- Create, update, and delete projects with deadlines and team members.
- Owner/admin access control for adding/removing members and deleting projects.
- Project Task Board endpoint (`GET /api/v1/projects/{id}/board`) grouping tasks into `TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, and `DONE`, with instant status transitions (`PATCH /api/v1/tasks/{id}/status`).

### 4. Collaboration, Notifications & Dashboard Analytics
- **Comments** on tasks (`GET/POST /api/v1/tasks/{taskId}/comments`).
- **Automatic In-App Notifications** triggered on project invites, task assignments, and comments (`GET /api/v1/notifications`, mark single or all read).
- **Dashboard Analytics** (`GET /api/v1/dashboard`) returning live counts for total, to-do, in-progress, completed, overdue, and assigned tasks plus total projects.

### 5. Real-Time 1-on-1 WebSocket Chat
- STOMP-over-WebSocket (`/ws`) messaging between registered users (`/app/chat.send` → `/topic/chat.{username}`) for instant live conversations without refreshing.

---

## REST API Reference

| Method | Endpoint | Description | Auth |
|---|---|---|---|
| `GET` | `/api/v1/health` | Health check | Public |
| `POST` | `/api/v1/auth/register` | Register a new user & return JWT | Public |
| `POST` | `/api/v1/auth/login` | Authenticate & return JWT | Public |
| `GET` | `/api/v1/users` | List registered users | JWT |
| `GET` / `PUT` | `/api/v1/users/me` | View or update current user profile | JWT |
| `PUT` | `/api/v1/users/me/password` | Change password | JWT |
| `PATCH` | `/api/v1/users/{username}/role` | Update user role | `ADMIN` |
| `GET` / `POST` | `/api/v1/tasks` | List user tasks / create task | JWT |
| `GET` / `PUT` / `DELETE` | `/api/v1/tasks/{id}` | Get, update, or delete task | JWT |
| `PATCH` | `/api/v1/tasks/{id}/complete` | Toggle completion status | JWT |
| `PATCH` | `/api/v1/tasks/{id}/status` | Move task status on Task Board | JWT |
| `GET` | `/api/v1/tasks/paginated` | Paginated & sorted tasks | JWT |
| `GET` | `/api/v1/tasks/search/paginated` | Paginated keyword search | JWT |
| `GET` | `/api/v1/tasks/assigned` | Tasks assigned to current user | JWT |
| `GET` | `/api/v1/tasks/export/csv` | Download tasks as CSV | JWT |
| `GET` / `POST` | `/api/v1/tasks/{taskId}/comments` | List or add task comments | JWT |
| `GET` / `POST` | `/api/v1/projects` | List or create projects | JWT |
| `GET` / `PUT` / `DELETE` | `/api/v1/projects/{id}` | Get, update, or delete project | JWT |
| `POST` / `DELETE` | `/api/v1/projects/{id}/members` | Add or remove project member | Owner/Admin |
| `GET` | `/api/v1/projects/{id}/board` | 4-column Task Board for project | Member/Owner |
| `GET` | `/api/v1/notifications` | List user notifications | JWT |
| `PATCH` | `/api/v1/notifications/{id}/read` | Mark notification as read | JWT |
| `PATCH` | `/api/v1/notifications/read-all` | Mark all notifications as read | JWT |
| `GET` | `/api/v1/dashboard` | Aggregated task & project stats | JWT |

---

## Running Locally

### 1. Backend (`backend/`)
Requires Java 17 and a running MongoDB instance (or `MONGODB_URI` pointing to MongoDB Atlas):
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 2. Frontend (`frontend/`)
Requires Node.js 18+:
```powershell
cd frontend
npm install
npm run dev
```
- App: `http://localhost:5173`

### 3. Docker Compose
```powershell
docker compose up --build
```
- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`
- MongoDB: `localhost:27017`

---

## Testing

```powershell
# Backend unit & MockMvc tests (15 tests)
cd backend
.\mvnw.cmd test

# Frontend lint & production build
cd frontend
npm run lint
npm run build
```

---

## Environment Variables (Production)

| Variable | Description | Default |
|---|---|---|
| `MONGODB_URI` | MongoDB Atlas connection string | `mongodb://localhost:27017/devtrack` |
| `MONGODB_DATABASE` | MongoDB database name | `devtrack` |
| `JWT_SECRET` | 32+ character HMAC-SHA256 secret key | Dev fallback |
| `PORT` | Backend server port | `8080` |
| `VITE_API_URL` | Backend API base URL for Vite build | `http://localhost:8080/api/v1` |

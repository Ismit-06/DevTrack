# DevTrack — Full-Stack Project & Task Management Platform

A Jira/Trello-inspired full-stack project management application built with **Java 17**, **Spring Boot 4.1.1**, **MongoDB**, **Spring Security + JWT**, **WebSockets (STOMP)**, and **React + Vite**.

---

## Features

### Backend (`backend/`)
- **JWT Authentication & RBAC**: Register/login with BCrypt password hashing, stateless JWT tokens, and role-based access control (`ADMIN`, `PROJECT_MANAGER`, `DEVELOPER`, `VIEWER`).
- **Advanced Task Management**: Priorities (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), Kanban statuses (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`), due dates, labels, subtasks, estimated/actual hours, keyword search, pagination, sorting, and CSV export (`GET /api/v1/tasks/export/csv`).
- **Project Management & Kanban Board**: Create projects, add/remove members (owner/admin only), and fetch 4-column Kanban boards (`GET /api/v1/projects/{id}/board`).
- **Collaboration & Notifications**: Task comments (`POST /api/v1/tasks/{taskId}/comments`) and automatic notifications on project invites, task assignments, and comments.
- **Dashboard Analytics**: Aggregated task & project metrics (`GET /api/v1/dashboard`).
- **Real-Time 1-on-1 WebSocket Chat**: STOMP over WebSocket (`/ws`) for live messaging between users.
- **Swagger / OpenAPI**: Interactive API documentation at `/swagger-ui.html`.

### Frontend (`frontend/`)
- Login & Register, Dashboard Stats, Task CRUD + Search + Filters + CSV Export + Comments, Projects & Kanban Board, Live 1-on-1 WebSocket Chat, Notifications, and Profile management.

---

## Running Locally

### 1. Backend
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 2. Frontend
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

---

## Environment Variables (Production / Cloud Deployment)

| Variable | Description | Default |
|---|---|---|
| `MONGODB_URI` | MongoDB Atlas connection string | `mongodb://localhost:27017/devtrack` |
| `MONGODB_DATABASE` | MongoDB database name | `devtrack` |
| `JWT_SECRET` | 32+ character HMAC secret key | Dev fallback |
| `PORT` | Server port | `8080` |
| `VITE_API_URL` | Backend API base URL for React build | `http://localhost:8080/api/v1` |

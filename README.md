# Simple Issue Tracker API

A clean RESTful Issue/Bug Tracker API built with **Kotlin** and **Ktor 3.5.0** (JVM 21) using `kotlinx.serialization` and an in-memory repository architecture.

---

## 🚀 Features

- **Full CRUD for Issues**:
  - `POST /issues` : Create a new issue (HTTP 201 Created).
  - `GET /issues` : List issues with query filter support (HTTP 200 OK).
  - `GET /issues/{id}` : Get issue by ID (HTTP 200 OK or 404 Not Found).
  - `PUT /issues/{id}` : Update issue details (HTTP 200 OK or 404 Not Found).
  - `DELETE /issues/{id}` : Delete an issue (HTTP 204 No Content or 404 Not Found).
- **Kotlin Enums**:
  - `IssueStatus`: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`
  - `IssuePriority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
- **Dedicated Status Transition**:
  - `PUT /issues/{id}/status` : Change issue status directly.
- **Filtering by Status and Priority**:
  - `GET /issues?status=OPEN&priority=HIGH`
- **Centralized Error Handling**:
  - Uniform JSON error envelope: `{"error": "<message>"}` with proper HTTP status codes (400, 404, 500).
- **Comprehensive Testing Suite**:
  - Over 20 Unit and Integration tests covering Repository, Service (Business Logic), and API routing.

---

## 🛠 Tech Stack & Architecture

- **Language**: Kotlin 2.4.0 (JVM 21)
- **Framework**: Ktor 3.5.0 (`EngineMain`, `Netty`)
- **Plugins & Libraries**:
  - `ktor-server-content-negotiation` & `kotlinx.serialization` (JSON)
  - `ktor-server-status-pages` (Centralized Exception Handling)
  - `ktor-server-test-host` & `kotlin.test`
- **Data Architecture**:
  - **Models Layer**: `com.example.models.Issue`, `IssueStatus`, `IssuePriority`, DTOs
  - **Repository Layer**: `IssueRepository`, `InMemoryIssueRepository` (Thread-safe with `ConcurrentHashMap` and `AtomicInteger`)
  - **Service Layer**: `IssueService` (Input validation, business rules)
  - **Routes Layer**: `com.example.routes.issueRoutes`

---

## 📦 Data Models

### 1. Issue
```json
{
  "id": 1,
  "title": "Fix memory leak in background worker",
  "description": "Worker threads not terminating gracefully",
  "status": "OPEN",
  "priority": "HIGH",
  "createdAt": "2026-08-21T14:38:00Z",
  "updatedAt": "2026-08-21T14:38:00Z"
}
```

### 2. Create Issue Request (`POST /issues`)
```json
{
  "title": "Fix memory leak in background worker",
  "description": "Worker threads not terminating gracefully",
  "priority": "HIGH",
  "status": "OPEN"
}
```

### 3. Update Issue Request (`PUT /issues/{id}`)
```json
{
  "title": "Updated Title",
  "description": "Updated Description",
  "status": "IN_PROGRESS",
  "priority": "CRITICAL"
}
```

### 4. Update Status Request (`PUT /issues/{id}/status`)
```json
{
  "status": "RESOLVED"
}
```

### 5. Error Response Envelope
```json
{
  "error": "Issue with id 999 not found"
}
```

---

## 📡 API Endpoints Reference

| Method | Endpoint | Description | Success Status | Error Codes |
|---|---|---|---|---|
| `GET` | `/` | Health check endpoint | `200 OK` | - |
| `GET` | `/issues` | List all issues (optional query params: `?status=...&priority=...`) | `200 OK` | `400 Bad Request` |
| `POST` | `/issues` | Create a new issue | `201 Created` | `400 Bad Request` |
| `GET` | `/issues/{id}` | Get issue by ID | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `PUT` | `/issues/{id}` | Update issue by ID | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `PUT` | `/issues/{id}/status` | Update only status of issue by ID | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `DELETE` | `/issues/{id}` | Delete issue by ID | `204 No Content` | `400 Bad Request`, `404 Not Found` |

---

## 🧪 Testing & Building

### Run Tests
```bash
./gradlew test
```

### Build Project
```bash
./gradlew build
```

### Run the Application
```bash
./gradlew run
```
The server will start at `http://localhost:8080`.

---

## 💻 Example cURL Commands

```bash
# 1. Create a new issue
curl -X POST http://localhost:8080/issues \
  -H "Content-Type: application/json" \
  -d '{"title":"Login crash on Android","description":"NullPointerException in AuthModule","priority":"CRITICAL","status":"OPEN"}'

# 2. Get all issues
curl -X GET http://localhost:8080/issues

# 3. Filter issues by status and priority
curl -X GET "http://localhost:8080/issues?status=OPEN&priority=CRITICAL"

# 4. Get issue by ID
curl -X GET http://localhost:8080/issues/1

# 5. Update issue status
curl -X PUT http://localhost:8080/issues/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS"}'

# 6. Update issue details
curl -X PUT http://localhost:8080/issues/1 \
  -H "Content-Type: application/json" \
  -d '{"title":"Login crash resolved in v1.2","priority":"LOW"}'

# 7. Delete issue
curl -X DELETE http://localhost:8080/issues/1
```

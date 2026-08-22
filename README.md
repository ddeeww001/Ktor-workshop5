# Simple Issue Tracker API

A lightweight, robust RESTful Issue & Bug Tracker API built with **Ktor 3.5.0** and **Kotlin 2.4.0** (JVM 21). Manage software issues with titles, descriptions, statuses, and priorities, perform dedicated status transitions, filter issues via query parameters, and handle errors gracefully with standardized JSON envelopes.

---

## 🎯 Overview & Key Features

- **Full Issue CRUD**:
  - Create, read, update, and delete issues with fields: `id`, `title`, `description`, `status`, and `priority`.
- **Kotlin Enums**:
  - Strongly typed `status` (`OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`).
  - Strongly typed `priority` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- **Dedicated Status Transition**:
  - `PUT /issues/{id}/status` modifies specifically the status field of an existing issue without requiring full resource payload.
- **Query Parameter Filtering**:
  - `GET /issues?status=...&priority=...` supports filtering by status, priority, or both simultaneously.
- **Thread-Safe In-Memory Storage**:
  - Fast in-memory state powered by `ConcurrentHashMap` and atomic ID generation with `AtomicInteger`. Resets cleanly on restart.
- **Uniform Error Envelope**:
  - Consistent JSON error response format `{"error": "<message>"}` across all 400 Bad Request, 404 Not Found, and 500 Internal Server Error responses.
- **Comprehensive Automated Test Suite**:
  - 24 automated unit and integration tests covering repository operations, service business rules, input validations, and HTTP routing.

---

## 🛠 Tech Stack

- **Framework**: Ktor 3.5.0 (`EngineMain`, Netty engine)
- **Language**: Kotlin 2.4.0 (JVM Toolchain 21)
- **Serialization**: `kotlinx.serialization` with `ktor-server-content-negotiation`
- **Error Handling**: `ktor-server-status-pages`
- **Testing**: `ktor-server-test-host` & `kotlin.test`
- **Logging**: Logback (`ch.qos.logback:logback-classic`)

---

## 🚀 Getting Started

### Prerequisites
- **JDK 21** installed and configured.

### Build and Run Commands

```bash
# 1. Run the server on http://localhost:8080
./gradlew run

# 2. Run the automated test suite (Unit & Integration tests)
./gradlew test

# 3. Build the application package
./gradlew build
```

Once started, the server listens at `http://0.0.0.0:8080`. Verify the server with:
```bash
curl -i http://localhost:8080/
# HTTP/1.1 200 OK
# Simple Issue Tracker API is running!
```

---

## 📦 Data Models & Enums

### 1. Enums
```kotlin
enum class IssueStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}

enum class IssuePriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
```

### 2. Issue Object
```json
{
  "id": 1,
  "title": "Database connection pool exhausted",
  "description": "Requests timeout during peak load",
  "status": "OPEN",
  "priority": "HIGH",
  "createdAt": "2026-08-21T14:38:00.123456Z",
  "updatedAt": "2026-08-21T14:38:00.123456Z"
}
```

### 3. Request Payloads

#### Create Issue Request (`POST /issues`)
```json
{
  "title": "Database connection pool exhausted",
  "description": "Requests timeout during peak load",
  "priority": "HIGH",
  "status": "OPEN"
}
```
*Note: `description` defaults to `""`, `priority` defaults to `"MEDIUM"`, and `status` defaults to `"OPEN"` if omitted.*

#### Update Issue Request (`PUT /issues/{id}`)
```json
{
  "title": "Database connection pool exhausted (Resolved)",
  "description": "Increased pool size to 50",
  "status": "RESOLVED",
  "priority": "MEDIUM"
}
```
*Note: All fields are optional. Only provided fields are updated; other fields retain their previous values.*

#### Update Status Request (`PUT /issues/{id}/status`)
```json
{
  "status": "IN_PROGRESS"
}
```

---

## 🚦 HTTP Status Codes & Error Envelope

### Standard Status Codes
- `200 OK` : Successful retrieval or modification.
- `201 Created` : Successful resource creation.
- `204 No Content` : Successful deletion.
- `400 Bad Request` : Validation failure, invalid query param, malformed JSON, or non-numeric ID.
- `404 Not Found` : Target issue ID does not exist.
- `500 Internal Server Error` : Uncaught internal server exception.

### Standard Error Envelope
Every `400`, `404`, and `500` error returns a standardized JSON object:
```json
{
  "error": "Issue with id 999 not found"
}
```

#### Canonical Error Messages
- **Blank Title (400)**: `title must not be blank`
- **Missing Issue (404)**: `Issue with id <id> not found`
- **Invalid ID Format (400)**: `Invalid issue id: '<input>'. Issue ID must be a positive integer (e.g. 1, 2, 3).`
- **Invalid Status Query (400)**: `Invalid status: '<input>'. Allowed values are: OPEN, IN_PROGRESS, RESOLVED, CLOSED`
- **Invalid Priority Query (400)**: `Invalid priority: '<input>'. Allowed values are: LOW, MEDIUM, HIGH, CRITICAL`
- **Missing Required JSON Fields (400)**: `Invalid request body: Missing required field '<fieldName>'. Please verify your JSON payload.`
- **Malformed JSON Body (400)**: `Invalid request body: Malformed JSON syntax or data type mismatch. Please verify your JSON payload.`
- **Internal Server Error (500)**: `Internal server error: <description>`

---

## 📡 API Endpoints Reference

| Method | Endpoint | Description | Request Body / Params | Success Status | Error Codes |
|:---:|---|---|---|:---:|:---:|
| `GET` | `/` | Health check endpoint | None | `200 OK` | - |
| `POST` | `/issues` | Create a new issue | `CreateIssueRequest` JSON | `201 Created` | `400 Bad Request` |
| `GET` | `/issues` | List all issues (optional filtering) | `?status=...&priority=...` | `200 OK` | `400 Bad Request` |
| `GET` | `/issues/stats` | Summary statistics & metrics | None | `200 OK` | - |
| `GET` | `/issues/{id}` | Get single issue by ID | Path Param `{id}` | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `PUT` | `/issues/{id}` | Update issue details | `UpdateIssueRequest` JSON | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `PUT` | `/issues/{id}/status` | Update only issue status | `UpdateStatusRequest` JSON | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `PATCH` | `/issues/{id}/priority` | Update only issue priority | `UpdatePriorityRequest` JSON | `200 OK` | `400 Bad Request`, `404 Not Found` |
| `POST` | `/issues/{id}/duplicate` | Clone an existing issue | Path Param `{id}` | `201 Created` | `400 Bad Request`, `404 Not Found` |
| `DELETE` | `/issues/closed` | Bulk purge all closed issues | None | `200 OK` | - |
| `DELETE` | `/issues/{id}` | Delete single issue by ID | Path Param `{id}` | `204 No Content` | `400 Bad Request`, `404 Not Found` |

---

### Detailed Endpoint Specifications & cURL Examples
- **Endpoint**: `GET /`
- **Description**: Returns a plain text welcome message confirming server health.
- **Response**: `200 OK` (`text/plain`)
```bash
curl -X GET http://localhost:8080/
```

---

### 2. Create Issue
- **Endpoint**: `POST /issues`
- **Description**: Creates a new issue with auto-generated incremental `id` and timestamps.
- **Request Headers**: `Content-Type: application/json`
- **Response**: `201 Created` (`application/json`)
```bash
curl -X POST http://localhost:8080/issues \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Fix login authentication timeout",
    "description": "Users reporting 504 gateway timeout",
    "priority": "HIGH",
    "status": "OPEN"
  }'
```

---

### 3. List All Issues
- **Endpoint**: `GET /issues`
- **Description**: Retrieves all tracked issues sorted by ID.
- **Response**: `200 OK` (`application/json`)
```bash
curl -X GET http://localhost:8080/issues
```

---

### 4. Filter Issues by Status or Priority
- **Endpoint**: `GET /issues?status={status}&priority={priority}`
- **Description**: Filters issues matching specific status and/or priority criteria.
- **Response**: `200 OK` (`application/json`)
```bash
# Filter only OPEN issues
curl -X GET "http://localhost:8080/issues?status=OPEN"

# Filter only HIGH priority issues
curl -X GET "http://localhost:8080/issues?priority=HIGH"

# Filter OPEN and HIGH priority issues simultaneously
curl -X GET "http://localhost:8080/issues?status=OPEN&priority=HIGH"
```

---

### 5. Get Issue by ID
- **Endpoint**: `GET /issues/{id}`
- **Description**: Retrieves a single issue by its integer ID.
- **Response**: `200 OK` on success, `404 Not Found` if the ID does not exist.
```bash
curl -X GET http://localhost:8080/issues/1
```

---

### 6. Update Issue
- **Endpoint**: `PUT /issues/{id}`
- **Description**: Updates one or more fields of an existing issue.
- **Request Headers**: `Content-Type: application/json`
- **Response**: `200 OK` with updated issue object.
```bash
curl -X PUT http://localhost:8080/issues/1 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Fix login authentication timeout (Updated)",
    "priority": "CRITICAL"
  }'
```

---

### 7. Update Issue Status
- **Endpoint**: `PUT /issues/{id}/status`
- **Description**: Transitions the status of an issue directly.
- **Request Headers**: `Content-Type: application/json`
- **Response**: `200 OK` with updated issue object.
```bash
curl -X PUT http://localhost:8080/issues/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "IN_PROGRESS"}'
```

---

### 8. Update Issue Priority (PATCH)
- **Endpoint**: `PATCH /issues/{id}/priority`
- **Description**: Updates only the priority of an existing issue.
- **Request Headers**: `Content-Type: application/json`
- **Response**: `200 OK` with updated issue object.
```bash
curl -X PATCH http://localhost:8080/issues/1/priority \
  -H "Content-Type: application/json" \
  -d '{"priority": "CRITICAL"}'
```

---

### 9. Duplicate Issue (POST Clone)
- **Endpoint**: `POST /issues/{id}/duplicate`
- **Description**: Clones an existing issue into a new issue with a new auto-increment ID and status reset to `OPEN`.
- **Response**: `201 Created` with duplicated issue object.
```bash
curl -X POST http://localhost:8080/issues/1/duplicate
```

---

### 10. Issue Statistics & Aggregations (GET Stats)
- **Endpoint**: `GET /issues/stats`
- **Description**: Returns statistical metrics, total count, and breakdowns by status and priority.
- **Response**: `200 OK` (`application/json`)
```bash
curl -X GET http://localhost:8080/issues/stats
```

---

### 11. Bulk Purge Closed Issues (DELETE Closed)
- **Endpoint**: `DELETE /issues/closed`
- **Description**: Bulk deletes all issues with status `CLOSED`.
- **Response**: `200 OK` with deleted count and confirmation message.
```bash
curl -X DELETE http://localhost:8080/issues/closed
```

---

### 12. Delete Issue by ID
- **Endpoint**: `DELETE /issues/{id}`
- **Description**: Permanently removes a single issue by its ID.
- **Response**: `204 No Content` on success, `404 Not Found` if not found.
```bash
curl -X DELETE http://localhost:8080/issues/1
```

---

## 🧪 Test Suite Summary

The project includes **57 automated tests** with 100% pass rate:

1. **Repository Layer Unit Tests** (`src/test/kotlin/repository/IssueRepositoryTest.kt`): 13 tests.
   - Incremental ID generation and timestamp assignment.
   - Retrieval by ID (existing and non-existing).
   - Fetching all issues sorted by ID.
   - Multi-field filtering (status and priority).
   - In-place field updates, status updates, and priority updates.
   - Issue duplication and cloning.
   - Issue statistics aggregation.
   - Bulk deletion of closed issues.
   - Deletion by ID and repository clearing.
2. **Service Layer Unit Tests** (`src/test/kotlin/service/IssueServiceTest.kt`): 19 tests.
   - Business validation (rejecting blank titles with `IllegalArgumentException`).
   - Title trimming and default field assignments.
   - Priority update and validation.
   - Duplication logic and reset status verification.
   - Statistical aggregation calculation.
   - Bulk deletion response generation.
   - Non-existent ID handling throwing `NoSuchElementException`.
   - Invalid ID validation (non-positive integers).
3. **HTTP Integration Tests** (`src/test/kotlin/ServerTest.kt`): 25 integration tests.
   - Root endpoint verification (`GET /`).
   - Positive/Happy Path tests for all 10 endpoints (`POST`, `GET`, `PUT`, `PATCH`, `DELETE`).
   - Negative/Error handling tests verifying HTTP `400 Bad Request` (blank title, non-numeric ID, negative ID, invalid enum queries, malformed JSON).
   - Negative/Error handling tests verifying HTTP `404 Not Found` (non-existent IDs across GET, PUT, PATCH, POST duplicate, DELETE).
   - Standardized error envelope verification.

```bash
# Execute test suite (prints every test case name and result)
./gradlew test
```

---

## 📚 Documentation & AI Pair Programming

- [**AGENTS.md**](AGENTS.md) : Architectural principles, coding conventions, error handling standards, and AI agent guidelines.
- [**AI_LOGS.md**](AI_LOGS.md) : Chronological log of AI pair-programming sessions, design decisions, implementation steps, and quality assurance logs.



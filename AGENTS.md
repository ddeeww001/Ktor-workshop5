# AGENTS.md

Guidelines, architectural specifications, and workflow rules for AI agents and developers working on the **Simple Issue Tracker API** project.

---

## 🎯 Project Overview

- **Project**: Simple Issue Tracker API
- **Framework**: Ktor 3.5.0 (`io.ktor:ktor-server-core`, `io.ktor:ktor-server-netty`)
- **Language**: Kotlin 2.4.0 (JVM Toolchain 21)
- **Serialization**: `kotlinx.serialization` (JSON)
- **Primary Goal**: Provide a robust, clean RESTful backend for tracking software issues and bugs with status transitions and multi-criteria filtering.

---

## 🏛 Architectural Principles

The project follows a clean multi-tier architecture with a simple separation of concerns:

1. **Routes Layer (`com.example.routes`)**: Handles HTTP requests (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`), parses parameters, and sends responses.
2. **Service Layer (`com.example.service`)**: Handles business logic, input validation (e.g., non-blank title, valid IDs), and error throwing.
3. **Repository Layer (`com.example.repository`)**: Stores and queries data in memory using thread-safe `ConcurrentHashMap` and `AtomicInteger`.
4. **Models Layer (`com.example.models`)**: Defines data models, request/response DTOs, and Enums (`IssueStatus`, `IssuePriority`).
5. **Plugins Layer (`com.example`)**: Configures JSON serialization and centralized error handling (`StatusPages`).

---

## 📋 Coding Standards & Conventions

1. **HTTP Status Code Discipline**:
   - `POST /issues`, `POST /issues/{id}/duplicate` -> `201 Created`
   - `GET /issues`, `GET /issues/stats`, `GET /issues/{id}`, `PUT /issues/{id}`, `PUT /issues/{id}/status`, `PATCH /issues/{id}/priority`, `DELETE /issues/closed` -> `200 OK`
   - `DELETE /issues/{id}` -> `204 No Content`
   - Client errors (validation, bad enum values, malformed JSON) -> `400 Bad Request`
   - Missing resources -> `404 Not Found`
   - Unhandled errors -> `500 Internal Server Error`

2. **Standardized Error Envelope**:
   - All HTTP `400`, `404`, and `500` errors MUST return JSON in the shape:
     ```json
     {
       "error": "<Clear, actionable error message explaining what failed and how to resolve it>"
     }
     ```
   - Examples:
     - `400 Bad Request`: `{"error": "Invalid issue id: 'abc'. Issue ID must be a positive integer (e.g. 1, 2, 3)."}`
     - `400 Bad Request`: `{"error": "Invalid status: 'INVALID'. Allowed values are: OPEN, IN_PROGRESS, RESOLVED, CLOSED"}`
     - `400 Bad Request`: `{"error": "Invalid request body: Missing required field 'title'. Please verify your JSON payload."}`
     - `404 Not Found`: `{"error": "Issue with id 999 not found"}`

3. **Kotlin Idioms**:
   - Prefer immutability (`val`, `.copy()`).
   - Use `asSequence()` for filtering and sorting collections when appropriate.
   - Use strongly typed Enums for discrete states (`IssueStatus`, `IssuePriority`).

---

## 🧪 Testing Guidelines

1. **Coverage Requirements**:
   - Every new feature or endpoint must be covered by automated tests.
   - Minimum of 5 unit tests for Repository and Business Logic.
   - Integration tests using Ktor `testApplication` verifying HTTP verbs and response status codes.

2. **Test Command**:
   ```bash
   ./gradlew test
   ```

3. **Build Command**:
   ```bash
   ./gradlew build
   ```

---

## 🚫 Git & Repository Hygiene

- **Never track build outputs**: Keep `build/`, `.gradle/`, `bin/`, and `.idea/` in `.gitignore`.
- **Language statistics**: Keep `.gitattributes` configured with `linguist-vendored=true` on Gradle wrapper files so GitHub accurately identifies the repository as pure Kotlin.

---

## 🤖 AI Agent Workflow & Instructions

When AI agents work on this repository, they must follow these operational rules:

1. **Planning Mode First**:
   - Always analyze requirements and research codebase impact before modifying source files.
   - Propose an implementation plan before executing major changes.
2. **Automated Verification**:
   - Run `./gradlew test` after every modification to verify that all 57 unit and integration tests pass without regression.
3. **No Unapproved Side Effects**:
   - Do not add untracked build artifacts or temporary files to Git.
   - Maintain clean documentation in `README.md`, `AGENTS.md`, and `AI_LOGS.md`.

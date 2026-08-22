package com.example

import com.example.models.BulkDeleteResponse
import com.example.models.CreateIssueRequest
import com.example.models.ErrorResponse
import com.example.models.Issue
import com.example.models.IssuePriority
import com.example.models.IssueStatsResponse
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import com.example.models.UpdatePriorityRequest
import com.example.models.UpdateStatusRequest
import com.example.repository.InMemoryIssueRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlin.test.*

class ServerTest {

    private fun ApplicationTestBuilder.setupTestApp(repository: InMemoryIssueRepository = InMemoryIssueRepository()): Pair<HttpClient, InMemoryIssueRepository> {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(repository)
        }
        val client = createClient {
            install(ContentNegotiation) {
                json()
            }
        }
        return Pair(client, repository)
    }

    // ==========================================
    // Positive Tests (Happy Path)
    // ==========================================

    @Test
    fun `test root endpoint returns 200 OK and welcome text`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.get("/")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("Simple Issue Tracker API is running!", response.bodyAsText())
    }

    @Test
    fun `test create issue with valid payload returns 201 Created`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateIssueRequest(
                    title = "Database Connection Timeout",
                    description = "Connection pool exhausted",
                    priority = IssuePriority.CRITICAL,
                    status = IssueStatus.OPEN
                )
            )
        }
        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<Issue>()
        assertEquals(1, created.id)
        assertEquals("Database Connection Timeout", created.title)
        assertEquals(IssuePriority.CRITICAL, created.priority)
        assertEquals(IssueStatus.OPEN, created.status)
        assertNotNull(created.createdAt)
    }

    @Test
    fun `test get all issues returns 200 OK with list`() = testApplication {
        val (client, repo) = setupTestApp()
        repo.create(CreateIssueRequest(title = "Bug 1"))
        repo.create(CreateIssueRequest(title = "Bug 2"))

        val response = client.get("/issues")
        assertEquals(HttpStatusCode.OK, response.status)
        val issues = response.body<List<Issue>>()
        assertEquals(2, issues.size)
    }

    @Test
    fun `test get issue by existing ID returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(CreateIssueRequest(title = "Crash on startup"))

        val response = client.get("/issues/${created.id}")
        assertEquals(HttpStatusCode.OK, response.status)
        val fetched = response.body<Issue>()
        assertEquals(created.id, fetched.id)
        assertEquals("Crash on startup", fetched.title)
    }

    @Test
    fun `test update issue details returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(CreateIssueRequest(title = "Initial Title"))

        val response = client.put("/issues/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(
                UpdateIssueRequest(
                    title = "Resolved Title",
                    description = "Added null checks",
                    priority = IssuePriority.LOW,
                    status = IssueStatus.RESOLVED
                )
            )
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<Issue>()
        assertEquals("Resolved Title", updated.title)
        assertEquals(IssueStatus.RESOLVED, updated.status)
        assertEquals(IssuePriority.LOW, updated.priority)
    }

    @Test
    fun `test update issue status PUT returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(CreateIssueRequest(title = "Status Bug", status = IssueStatus.OPEN))

        val response = client.put("/issues/${created.id}/status") {
            contentType(ContentType.Application.Json)
            setBody(UpdateStatusRequest(status = IssueStatus.IN_PROGRESS))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<Issue>()
        assertEquals(IssueStatus.IN_PROGRESS, updated.status)
    }

    @Test
    fun `test update issue priority PATCH returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(CreateIssueRequest(title = "Priority Bug", priority = IssuePriority.LOW))

        val response = client.patch("/issues/${created.id}/priority") {
            contentType(ContentType.Application.Json)
            setBody(UpdatePriorityRequest(priority = IssuePriority.CRITICAL))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<Issue>()
        assertEquals(IssuePriority.CRITICAL, updated.priority)
    }

    @Test
    fun `test duplicate issue POST returns 201 Created`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(
            CreateIssueRequest(
                title = "Original Issue",
                description = "Details",
                priority = IssuePriority.HIGH,
                status = IssueStatus.RESOLVED
            )
        )

        val response = client.post("/issues/${created.id}/duplicate")
        assertEquals(HttpStatusCode.Created, response.status)
        val duplicated = response.body<Issue>()
        assertEquals(2, duplicated.id)
        assertEquals("Copy of Original Issue", duplicated.title)
        assertEquals(IssueStatus.OPEN, duplicated.status)
        assertEquals(IssuePriority.HIGH, duplicated.priority)
    }

    @Test
    fun `test filter issues by status and priority returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        repo.create(CreateIssueRequest(title = "Bug 1", status = IssueStatus.OPEN, priority = IssuePriority.HIGH))
        repo.create(CreateIssueRequest(title = "Bug 2", status = IssueStatus.CLOSED, priority = IssuePriority.HIGH))
        repo.create(CreateIssueRequest(title = "Bug 3", status = IssueStatus.OPEN, priority = IssuePriority.LOW))

        val response = client.get("/issues?status=OPEN&priority=HIGH")
        assertEquals(HttpStatusCode.OK, response.status)
        val list = response.body<List<Issue>>()
        assertEquals(1, list.size)
        assertEquals("Bug 1", list[0].title)
    }

    @Test
    fun `test get issue statistics GET stats returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        repo.create(CreateIssueRequest(title = "Bug 1", status = IssueStatus.OPEN, priority = IssuePriority.HIGH))
        repo.create(CreateIssueRequest(title = "Bug 2", status = IssueStatus.CLOSED, priority = IssuePriority.LOW))

        val response = client.get("/issues/stats")
        assertEquals(HttpStatusCode.OK, response.status)
        val stats = response.body<IssueStatsResponse>()
        assertEquals(2, stats.totalIssues)
        assertEquals(1, stats.byStatus[IssueStatus.OPEN])
        assertEquals(1, stats.byStatus[IssueStatus.CLOSED])
    }

    @Test
    fun `test bulk delete closed issues DELETE closed returns 200 OK`() = testApplication {
        val (client, repo) = setupTestApp()
        repo.create(CreateIssueRequest(title = "Open Bug", status = IssueStatus.OPEN))
        repo.create(CreateIssueRequest(title = "Closed Bug 1", status = IssueStatus.CLOSED))
        repo.create(CreateIssueRequest(title = "Closed Bug 2", status = IssueStatus.CLOSED))

        val response = client.delete("/issues/closed")
        assertEquals(HttpStatusCode.OK, response.status)
        val bulkResult = response.body<BulkDeleteResponse>()
        assertEquals(2, bulkResult.deletedCount)
        assertTrue(bulkResult.message.contains("Successfully deleted 2"))

        val remaining = repo.getAll()
        assertEquals(1, remaining.size)
        assertEquals("Open Bug", remaining[0].title)
    }

    @Test
    fun `test delete single issue by ID returns 204 No Content`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(CreateIssueRequest(title = "To be deleted"))

        val response = client.delete("/issues/${created.id}")
        assertEquals(HttpStatusCode.NoContent, response.status)
        assertNull(repo.getById(created.id))
    }

    // ==========================================
    // Negative Tests (Error Paths & Validations)
    // ==========================================

    @Test
    fun `test create issue with blank title returns 400 Bad Request`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody(CreateIssueRequest(title = "    "))
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("title must not be blank", error.error)
    }

    @Test
    fun `test get issue by non-existent ID returns 404 Not Found`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.get("/issues/999")
        assertEquals(HttpStatusCode.NotFound, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", error.error)
    }

    @Test
    fun `test get issue with non-numeric ID returns 400 Bad Request`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.get("/issues/abc")
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.error.contains("Invalid issue id: 'abc'"))
    }

    @Test
    fun `test get issue with negative ID returns 400 Bad Request`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.get("/issues/-5")
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.error.contains("Invalid issue id: '-5'"))
    }

    @Test
    fun `test update non-existent issue returns 404 Not Found`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.put("/issues/999") {
            contentType(ContentType.Application.Json)
            setBody(UpdateIssueRequest(title = "New Title"))
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", error.error)
    }

    @Test
    fun `test update issue with blank title returns 400 Bad Request`() = testApplication {
        val (client, repo) = setupTestApp()
        val created = repo.create(CreateIssueRequest(title = "Valid Title"))

        val response = client.put("/issues/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(UpdateIssueRequest(title = "   "))
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("title must not be blank", error.error)
    }

    @Test
    fun `test update status of non-existent issue returns 404 Not Found`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.put("/issues/999/status") {
            contentType(ContentType.Application.Json)
            setBody(UpdateStatusRequest(status = IssueStatus.CLOSED))
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", error.error)
    }

    @Test
    fun `test update priority of non-existent issue returns 404 Not Found`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.patch("/issues/999/priority") {
            contentType(ContentType.Application.Json)
            setBody(UpdatePriorityRequest(priority = IssuePriority.HIGH))
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", error.error)
    }

    @Test
    fun `test duplicate non-existent issue returns 404 Not Found`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.post("/issues/999/duplicate")
        assertEquals(HttpStatusCode.NotFound, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", error.error)
    }

    @Test
    fun `test filter issues with invalid status enum returns 400 Bad Request`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.get("/issues?status=INVALID_STATUS")
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.error.contains("Invalid status: 'INVALID_STATUS'"))
    }

    @Test
    fun `test filter issues with invalid priority enum returns 400 Bad Request`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.get("/issues?priority=UNKNOWN_PRIORITY")
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.error.contains("Invalid priority: 'UNKNOWN_PRIORITY'"))
    }

    @Test
    fun `test delete non-existent issue returns 404 Not Found`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.delete("/issues/999")
        assertEquals(HttpStatusCode.NotFound, response.status)
        val error = response.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", error.error)
    }

    @Test
    fun `test malformed JSON body returns 400 Bad Request`() = testApplication {
        val (client, _) = setupTestApp()
        val response = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody("{ \"invalid_json\": ")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.error.contains("Invalid request body"))
    }
}

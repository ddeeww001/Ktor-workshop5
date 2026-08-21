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
import io.ktor.server.testing.testApplication
import kotlin.test.*

class ServerTest {

    @Test
    fun `test root endpoint returns welcome message`() = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting()
        }

        val response = client.get("/")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("Simple Issue Tracker API is running!", response.bodyAsText())
    }

    @Test
    fun `test full CRUD and filtering lifecycle for issues`() = testApplication {
        val repo = InMemoryIssueRepository()
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(repo)
        }

        val client = createClient {
            install(ContentNegotiation) {
                json()
            }
        }

        // 1. Initially empty
        val initialGet = client.get("/issues")
        assertEquals(HttpStatusCode.OK, initialGet.status)
        val initialList = initialGet.body<List<Issue>>()
        assertTrue(initialList.isEmpty())

        // 2. Create Issue 1
        val createResp1 = client.post("/issues") {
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
        assertEquals(HttpStatusCode.Created, createResp1.status)
        val issue1 = createResp1.body<Issue>()
        assertEquals(1, issue1.id)
        assertEquals("Database Connection Timeout", issue1.title)
        assertEquals(IssuePriority.CRITICAL, issue1.priority)
        assertEquals(IssueStatus.OPEN, issue1.status)

        // 3. Create Issue 2
        val createResp2 = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateIssueRequest(
                    title = "Typo in header",
                    description = "Change Home to Homepage",
                    priority = IssuePriority.LOW,
                    status = IssueStatus.OPEN
                )
            )
        }
        assertEquals(HttpStatusCode.Created, createResp2.status)
        val issue2 = createResp2.body<Issue>()
        assertEquals(2, issue2.id)

        // 4. Get by ID
        val getByIdResp = client.get("/issues/1")
        assertEquals(HttpStatusCode.OK, getByIdResp.status)
        val fetched1 = getByIdResp.body<Issue>()
        assertEquals(issue1.id, fetched1.id)
        assertEquals("Database Connection Timeout", fetched1.title)

        // 5. Update status
        val updateStatusResp = client.put("/issues/1/status") {
            contentType(ContentType.Application.Json)
            setBody(UpdateStatusRequest(status = IssueStatus.IN_PROGRESS))
        }
        assertEquals(HttpStatusCode.OK, updateStatusResp.status)
        val statusUpdated = updateStatusResp.body<Issue>()
        assertEquals(IssueStatus.IN_PROGRESS, statusUpdated.status)

        // 6. Update fields
        val updateResp = client.put("/issues/2") {
            contentType(ContentType.Application.Json)
            setBody(
                UpdateIssueRequest(
                    title = "Fixed Typo in header",
                    priority = IssuePriority.MEDIUM
                )
            )
        }
        assertEquals(HttpStatusCode.OK, updateResp.status)
        val updated2 = updateResp.body<Issue>()
        assertEquals("Fixed Typo in header", updated2.title)
        assertEquals(IssuePriority.MEDIUM, updated2.priority)

        // 7. Filter issues by status
        val filterStatusResp = client.get("/issues?status=IN_PROGRESS")
        assertEquals(HttpStatusCode.OK, filterStatusResp.status)
        val inProgressList = filterStatusResp.body<List<Issue>>()
        assertEquals(1, inProgressList.size)
        assertEquals(1, inProgressList[0].id)

        // 8. Filter issues by priority
        val filterPriorityResp = client.get("/issues?priority=MEDIUM")
        assertEquals(HttpStatusCode.OK, filterPriorityResp.status)
        val mediumList = filterPriorityResp.body<List<Issue>>()
        assertEquals(1, mediumList.size)
        assertEquals(2, mediumList[0].id)

        // 9. Delete Issue 1
        val deleteResp = client.delete("/issues/1")
        assertEquals(HttpStatusCode.NoContent, deleteResp.status)

        // 10. Verify Issue 1 deleted
        val getDeletedResp = client.get("/issues/1")
        assertEquals(HttpStatusCode.NotFound, getDeletedResp.status)
    }

    @Test
    fun `test additional endpoints PATCH priority, GET stats, POST duplicate, DELETE closed`() = testApplication {
        val repo = InMemoryIssueRepository()
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting(repo)
        }

        val client = createClient {
            install(ContentNegotiation) {
                json()
            }
        }

        // 1. Create an issue
        val createResp = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateIssueRequest(
                    title = "Payment gateway error",
                    description = "Card verification failing",
                    priority = IssuePriority.LOW,
                    status = IssueStatus.OPEN
                )
            )
        }
        assertEquals(HttpStatusCode.Created, createResp.status)
        val created = createResp.body<Issue>()

        // 2. PATCH /issues/{id}/priority
        val patchResp = client.patch("/issues/${created.id}/priority") {
            contentType(ContentType.Application.Json)
            setBody(UpdatePriorityRequest(priority = IssuePriority.CRITICAL))
        }
        assertEquals(HttpStatusCode.OK, patchResp.status)
        val patched = patchResp.body<Issue>()
        assertEquals(IssuePriority.CRITICAL, patched.priority)

        // 3. POST /issues/{id}/duplicate
        val dupResp = client.post("/issues/${created.id}/duplicate")
        assertEquals(HttpStatusCode.Created, dupResp.status)
        val duplicated = dupResp.body<Issue>()
        assertEquals(2, duplicated.id)
        assertEquals("Copy of Payment gateway error", duplicated.title)
        assertEquals(IssuePriority.CRITICAL, duplicated.priority)

        // Close issue 1
        client.put("/issues/1/status") {
            contentType(ContentType.Application.Json)
            setBody(UpdateStatusRequest(status = IssueStatus.CLOSED))
        }

        // 4. GET /issues/stats
        val statsResp = client.get("/issues/stats")
        assertEquals(HttpStatusCode.OK, statsResp.status)
        val stats = statsResp.body<IssueStatsResponse>()
        assertEquals(2, stats.totalIssues)
        assertEquals(1, stats.byStatus[IssueStatus.CLOSED])
        assertEquals(1, stats.byStatus[IssueStatus.OPEN])

        // 5. DELETE /issues/closed
        val deleteClosedResp = client.delete("/issues/closed")
        assertEquals(HttpStatusCode.OK, deleteClosedResp.status)
        val bulkDelete = deleteClosedResp.body<BulkDeleteResponse>()
        assertEquals(1, bulkDelete.deletedCount)

        // Verify issue 1 is gone, issue 2 remains
        val remaining = client.get("/issues").body<List<Issue>>()
        assertEquals(1, remaining.size)
        assertEquals(2, remaining[0].id)
    }

    @Test
    fun `test error handling for invalid input and not found`() = testApplication {
        application {
            configureSerialization()
            configureStatusPages()
            configureRouting()
        }

        val client = createClient {
            install(ContentNegotiation) {
                json()
            }
        }

        // Create with blank title
        val blankTitleResp = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody(CreateIssueRequest(title = "   "))
        }
        assertEquals(HttpStatusCode.BadRequest, blankTitleResp.status)
        val blankError = blankTitleResp.body<ErrorResponse>()
        assertEquals("title must not be blank", blankError.error)

        // Get non-existent issue
        val notFoundResp = client.get("/issues/999")
        assertEquals(HttpStatusCode.NotFound, notFoundResp.status)
        val notFoundError = notFoundResp.body<ErrorResponse>()
        assertEquals("Issue with id 999 not found", notFoundError.error)

        // Invalid ID format
        val invalidIdResp = client.get("/issues/abc")
        assertEquals(HttpStatusCode.BadRequest, invalidIdResp.status)
        val invalidIdError = invalidIdResp.body<ErrorResponse>()
        assertTrue(invalidIdError.error.contains("Invalid issue id: 'abc'"))

        // Invalid filter query parameter
        val invalidFilterResp = client.get("/issues?status=UNKNOWN_STATUS")
        assertEquals(HttpStatusCode.BadRequest, invalidFilterResp.status)
        val invalidFilterError = invalidFilterResp.body<ErrorResponse>()
        assertTrue(invalidFilterError.error.contains("Invalid status"))
    }
}

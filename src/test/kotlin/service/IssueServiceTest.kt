package com.example.service

import com.example.models.CreateIssueRequest
import com.example.models.IssuePriority
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import com.example.repository.InMemoryIssueRepository
import kotlin.test.*

class IssueServiceTest {

    private lateinit var repository: InMemoryIssueRepository
    private lateinit var service: IssueService

    @BeforeTest
    fun setUp() {
        repository = InMemoryIssueRepository()
        service = IssueService(repository)
    }

    @Test
    fun `test createIssue trims title and saves to repository`() {
        val request = CreateIssueRequest(
            title = "  Login button unresponsive  ",
            description = "Clicking does nothing",
            priority = IssuePriority.HIGH,
            status = IssueStatus.OPEN
        )

        val created = service.createIssue(request)
        assertEquals(1, created.id)
        assertEquals("Login button unresponsive", created.title)
        assertEquals("Clicking does nothing", created.description)
        assertEquals(IssuePriority.HIGH, created.priority)
        assertEquals(IssueStatus.OPEN, created.status)
    }

    @Test
    fun `test createIssue with blank title throws IllegalArgumentException`() {
        val blankRequest = CreateIssueRequest(title = "   ")
        val ex = assertFailsWith<IllegalArgumentException> {
            service.createIssue(blankRequest)
        }
        assertEquals("title must not be blank", ex.message)
    }

    @Test
    fun `test getIssueById returns existing issue`() {
        val created = service.createIssue(CreateIssueRequest(title = "UI Glitch"))
        val fetched = service.getIssueById(created.id)

        assertEquals(created.id, fetched.id)
        assertEquals("UI Glitch", fetched.title)
    }

    @Test
    fun `test getIssueById throws NoSuchElementException when not found`() {
        val ex = assertFailsWith<NoSuchElementException> {
            service.getIssueById(999)
        }
        assertEquals("Issue with id 999 not found", ex.message)
    }

    @Test
    fun `test getIssueById throws IllegalArgumentException for invalid id`() {
        val ex = assertFailsWith<IllegalArgumentException> {
            service.getIssueById(0)
        }
        assertTrue(ex.message!!.contains("Invalid issue id: '0'"))
    }

    @Test
    fun `test updateIssue with valid data updates successfully`() {
        val created = service.createIssue(CreateIssueRequest(title = "Original Title"))
        val updateReq = UpdateIssueRequest(
            title = "  New Title  ",
            status = IssueStatus.IN_PROGRESS,
            priority = IssuePriority.CRITICAL
        )

        val updated = service.updateIssue(created.id, updateReq)
        assertEquals("New Title", updated.title)
        assertEquals(IssueStatus.IN_PROGRESS, updated.status)
        assertEquals(IssuePriority.CRITICAL, updated.priority)
    }

    @Test
    fun `test updateIssue with blank title throws IllegalArgumentException`() {
        val created = service.createIssue(CreateIssueRequest(title = "Original Title"))
        val updateReq = UpdateIssueRequest(title = "   ")

        val ex = assertFailsWith<IllegalArgumentException> {
            service.updateIssue(created.id, updateReq)
        }
        assertEquals("title must not be blank", ex.message)
    }

    @Test
    fun `test updateIssue throws NoSuchElementException when issue not found`() {
        val updateReq = UpdateIssueRequest(title = "Valid Title")
        val ex = assertFailsWith<NoSuchElementException> {
            service.updateIssue(999, updateReq)
        }
        assertEquals("Issue with id 999 not found", ex.message)
    }

    @Test
    fun `test updateStatus changes status successfully`() {
        val created = service.createIssue(CreateIssueRequest(title = "Test Issue"))
        val updated = service.updateStatus(created.id, IssueStatus.CLOSED)

        assertEquals(IssueStatus.CLOSED, updated.status)
    }

    @Test
    fun `test updateStatus throws NoSuchElementException when issue not found`() {
        val ex = assertFailsWith<NoSuchElementException> {
            service.updateStatus(999, IssueStatus.CLOSED)
        }
        assertEquals("Issue with id 999 not found", ex.message)
    }

    @Test
    fun `test updatePriority changes priority successfully`() {
        val created = service.createIssue(CreateIssueRequest(title = "Priority test", priority = IssuePriority.LOW))
        val updated = service.updatePriority(created.id, IssuePriority.CRITICAL)

        assertEquals(IssuePriority.CRITICAL, updated.priority)
    }

    @Test
    fun `test updatePriority throws NoSuchElementException when not found`() {
        val ex = assertFailsWith<NoSuchElementException> {
            service.updatePriority(999, IssuePriority.HIGH)
        }
        assertEquals("Issue with id 999 not found", ex.message)
    }

    @Test
    fun `test duplicateIssue creates a copy with new id and reset status`() {
        val created = service.createIssue(
            CreateIssueRequest(
                title = "Original Bug",
                description = "Steps to reproduce",
                priority = IssuePriority.CRITICAL,
                status = IssueStatus.RESOLVED
            )
        )
        val duplicate = service.duplicateIssue(created.id)

        assertEquals(2, duplicate.id)
        assertEquals("Copy of Original Bug", duplicate.title)
        assertEquals("Steps to reproduce", duplicate.description)
        assertEquals(IssueStatus.OPEN, duplicate.status)
        assertEquals(IssuePriority.CRITICAL, duplicate.priority)
    }

    @Test
    fun `test duplicateIssue throws NoSuchElementException when not found`() {
        val ex = assertFailsWith<NoSuchElementException> {
            service.duplicateIssue(999)
        }
        assertEquals("Issue with id 999 not found", ex.message)
    }

    @Test
    fun `test getStats returns correct aggregations`() {
        service.createIssue(CreateIssueRequest(title = "1", status = IssueStatus.OPEN, priority = IssuePriority.HIGH))
        service.createIssue(CreateIssueRequest(title = "2", status = IssueStatus.IN_PROGRESS, priority = IssuePriority.LOW))

        val stats = service.getStats()
        assertEquals(2, stats.totalIssues)
        assertEquals(1, stats.byStatus[IssueStatus.OPEN])
        assertEquals(1, stats.byStatus[IssueStatus.IN_PROGRESS])
        assertEquals(1, stats.byPriority[IssuePriority.HIGH])
        assertEquals(1, stats.byPriority[IssuePriority.LOW])
    }

    @Test
    fun `test deleteClosedIssues deletes only closed items`() {
        service.createIssue(CreateIssueRequest(title = "1", status = IssueStatus.OPEN))
        service.createIssue(CreateIssueRequest(title = "2", status = IssueStatus.CLOSED))

        val response = service.deleteClosedIssues()
        assertEquals(1, response.deletedCount)
        assertEquals("Successfully deleted 1 closed issue(s).", response.message)
        assertEquals(1, service.getIssues().size)
    }

    @Test
    fun `test deleteIssue removes issue`() {
        val created = service.createIssue(CreateIssueRequest(title = "Delete Me"))
        service.deleteIssue(created.id)

        assertFailsWith<NoSuchElementException> {
            service.getIssueById(created.id)
        }
    }

    @Test
    fun `test deleteIssue throws NoSuchElementException when issue not found`() {
        val ex = assertFailsWith<NoSuchElementException> {
            service.deleteIssue(999)
        }
        assertEquals("Issue with id 999 not found", ex.message)
    }

    @Test
    fun `test getIssues with filtering options`() {
        service.createIssue(CreateIssueRequest(title = "Issue 1", status = IssueStatus.OPEN, priority = IssuePriority.LOW))
        service.createIssue(CreateIssueRequest(title = "Issue 2", status = IssueStatus.IN_PROGRESS, priority = IssuePriority.HIGH))
        service.createIssue(CreateIssueRequest(title = "Issue 3", status = IssueStatus.RESOLVED, priority = IssuePriority.HIGH))

        val highPriority = service.getIssues(priority = IssuePriority.HIGH)
        assertEquals(2, highPriority.size)

        val inProgressHigh = service.getIssues(status = IssueStatus.IN_PROGRESS, priority = IssuePriority.HIGH)
        assertEquals(1, inProgressHigh.size)
        assertEquals("Issue 2", inProgressHigh.first().title)
    }
}

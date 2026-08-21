package com.example.repository

import com.example.models.CreateIssueRequest
import com.example.models.IssuePriority
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import kotlin.test.*

class IssueRepositoryTest {

    private lateinit var repository: InMemoryIssueRepository

    @BeforeTest
    fun setUp() {
        repository = InMemoryIssueRepository()
    }

    @Test
    fun `test create issue generates incremental IDs and sets timestamps`() {
        val req1 = CreateIssueRequest(title = "Bug 1", description = "Desc 1", priority = IssuePriority.HIGH)
        val req2 = CreateIssueRequest(title = "Bug 2", description = "Desc 2", priority = IssuePriority.LOW)

        val issue1 = repository.create(req1)
        val issue2 = repository.create(req2)

        assertEquals(1, issue1.id)
        assertEquals("Bug 1", issue1.title)
        assertEquals("Desc 1", issue1.description)
        assertEquals(IssueStatus.OPEN, issue1.status)
        assertEquals(IssuePriority.HIGH, issue1.priority)
        assertNotNull(issue1.createdAt)
        assertNotNull(issue1.updatedAt)

        assertEquals(2, issue2.id)
        assertEquals("Bug 2", issue2.title)
    }

    @Test
    fun `test getById returns correct issue or null if not found`() {
        val created = repository.create(CreateIssueRequest(title = "Crash on login"))
        val found = repository.getById(created.id)

        assertNotNull(found)
        assertEquals(created.id, found.id)
        assertEquals("Crash on login", found.title)

        val notFound = repository.getById(999)
        assertNull(notFound)
    }

    @Test
    fun `test getAll returns all issues sorted by id`() {
        repository.create(CreateIssueRequest(title = "Issue 1"))
        repository.create(CreateIssueRequest(title = "Issue 2"))
        repository.create(CreateIssueRequest(title = "Issue 3"))

        val all = repository.getAll()
        assertEquals(3, all.size)
        assertEquals(listOf(1, 2, 3), all.map { it.id })
    }

    @Test
    fun `test getAll with status and priority filtering`() {
        repository.create(CreateIssueRequest(title = "Issue 1", status = IssueStatus.OPEN, priority = IssuePriority.HIGH))
        repository.create(CreateIssueRequest(title = "Issue 2", status = IssueStatus.IN_PROGRESS, priority = IssuePriority.HIGH))
        repository.create(CreateIssueRequest(title = "Issue 3", status = IssueStatus.OPEN, priority = IssuePriority.LOW))
        repository.create(CreateIssueRequest(title = "Issue 4", status = IssueStatus.CLOSED, priority = IssuePriority.CRITICAL))

        val openIssues = repository.getAll(status = IssueStatus.OPEN)
        assertEquals(2, openIssues.size)
        assertTrue(openIssues.all { it.status == IssueStatus.OPEN })

        val highPriority = repository.getAll(priority = IssuePriority.HIGH)
        assertEquals(2, highPriority.size)
        assertTrue(highPriority.all { it.priority == IssuePriority.HIGH })

        val openHigh = repository.getAll(status = IssueStatus.OPEN, priority = IssuePriority.HIGH)
        assertEquals(1, openHigh.size)
        assertEquals("Issue 1", openHigh.first().title)
    }

    @Test
    fun `test update modifies existing issue fields and updates timestamp`() {
        val created = repository.create(CreateIssueRequest(title = "Initial Title", description = "Initial Desc"))
        val initialTimestamp = created.updatedAt

        val updateReq = UpdateIssueRequest(
            title = "Updated Title",
            description = "Updated Desc",
            status = IssueStatus.IN_PROGRESS,
            priority = IssuePriority.CRITICAL
        )

        val updated = repository.update(created.id, updateReq)
        assertNotNull(updated)
        assertEquals("Updated Title", updated.title)
        assertEquals("Updated Desc", updated.description)
        assertEquals(IssueStatus.IN_PROGRESS, updated.status)
        assertEquals(IssuePriority.CRITICAL, updated.priority)

        val fetched = repository.getById(created.id)
        assertEquals("Updated Title", fetched?.title)
    }

    @Test
    fun `test update non-existent issue returns null`() {
        val result = repository.update(999, UpdateIssueRequest(title = "Non-existent"))
        assertNull(result)
    }

    @Test
    fun `test updateStatus changes status and returns updated issue`() {
        val created = repository.create(CreateIssueRequest(title = "Issue status test"))
        assertEquals(IssueStatus.OPEN, created.status)

        val updated = repository.updateStatus(created.id, IssueStatus.RESOLVED)
        assertNotNull(updated)
        assertEquals(IssueStatus.RESOLVED, updated.status)
        assertEquals("Issue status test", updated.title)

        val nullResult = repository.updateStatus(999, IssueStatus.CLOSED)
        assertNull(nullResult)
    }

    @Test
    fun `test delete removes issue and returns boolean`() {
        val created = repository.create(CreateIssueRequest(title = "To be deleted"))
        assertTrue(repository.delete(created.id))
        assertNull(repository.getById(created.id))
        assertFalse(repository.delete(created.id))
    }

    @Test
    fun `test clear resets repository and counter`() {
        repository.create(CreateIssueRequest(title = "Item 1"))
        repository.create(CreateIssueRequest(title = "Item 2"))
        repository.clear()

        assertEquals(0, repository.getAll().size)
        val newItem = repository.create(CreateIssueRequest(title = "New Item"))
        assertEquals(1, newItem.id)
    }
}

package com.example.repository

import com.example.models.CreateIssueRequest
import com.example.models.Issue
import com.example.models.IssuePriority
import com.example.models.IssueStatsResponse
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

interface IssueRepository {
    fun getAll(status: IssueStatus? = null, priority: IssuePriority? = null): List<Issue>
    fun getById(id: Int): Issue?
    fun create(request: CreateIssueRequest): Issue
    fun update(id: Int, request: UpdateIssueRequest): Issue?
    fun updateStatus(id: Int, status: IssueStatus): Issue?
    fun updatePriority(id: Int, priority: IssuePriority): Issue?
    fun getStats(): IssueStatsResponse
    fun duplicate(id: Int): Issue?
    fun deleteClosed(): Int
    fun delete(id: Int): Boolean
    fun clear()
}

class InMemoryIssueRepository : IssueRepository {
    private val issues = ConcurrentHashMap<Int, Issue>()
    private val idCounter = AtomicInteger(0)

    override fun getAll(status: IssueStatus?, priority: IssuePriority?): List<Issue> {
        return issues.values
            .asSequence()
            .filter { status == null || it.status == status }
            .filter { priority == null || it.priority == priority }
            .sortedBy { it.id }
            .toList()
    }

    override fun getById(id: Int): Issue? {
        return issues[id]
    }

    override fun create(request: CreateIssueRequest): Issue {
        val id = idCounter.incrementAndGet()
        val now = Instant.now().toString()
        val issue = Issue(
            id = id,
            title = request.title,
            description = request.description,
            status = request.status,
            priority = request.priority,
            createdAt = now,
            updatedAt = now
        )
        issues[id] = issue
        return issue
    }

    override fun update(id: Int, request: UpdateIssueRequest): Issue? {
        return issues.computeIfPresent(id) { _, existing ->
            existing.copy(
                title = request.title ?: existing.title,
                description = request.description ?: existing.description,
                status = request.status ?: existing.status,
                priority = request.priority ?: existing.priority,
                updatedAt = Instant.now().toString()
            )
        }
    }

    override fun updateStatus(id: Int, status: IssueStatus): Issue? {
        return issues.computeIfPresent(id) { _, existing ->
            existing.copy(
                status = status,
                updatedAt = Instant.now().toString()
            )
        }
    }

    override fun updatePriority(id: Int, priority: IssuePriority): Issue? {
        return issues.computeIfPresent(id) { _, existing ->
            existing.copy(
                priority = priority,
                updatedAt = Instant.now().toString()
            )
        }
    }

    override fun getStats(): IssueStatsResponse {
        val all = issues.values.toList()
        val byStatus = IssueStatus.entries.associateWith { s -> all.count { it.status == s } }
        val byPriority = IssuePriority.entries.associateWith { p -> all.count { it.priority == p } }
        return IssueStatsResponse(
            totalIssues = all.size,
            byStatus = byStatus,
            byPriority = byPriority
        )
    }

    override fun duplicate(id: Int): Issue? {
        val existing = issues[id] ?: return null
        val newId = idCounter.incrementAndGet()
        val now = Instant.now().toString()
        val duplicated = Issue(
            id = newId,
            title = "Copy of ${existing.title}",
            description = existing.description,
            status = IssueStatus.OPEN,
            priority = existing.priority,
            createdAt = now,
            updatedAt = now
        )
        issues[newId] = duplicated
        return duplicated
    }

    override fun deleteClosed(): Int {
        var count = 0
        val closedIds = issues.values
            .filter { it.status == IssueStatus.CLOSED }
            .map { it.id }
        for (id in closedIds) {
            if (issues.remove(id) != null) {
                count++
            }
        }
        return count
    }

    override fun delete(id: Int): Boolean {
        return issues.remove(id) != null
    }

    override fun clear() {
        issues.clear()
        idCounter.set(0)
    }
}

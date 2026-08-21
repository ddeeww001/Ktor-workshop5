package com.example.service

import com.example.models.BulkDeleteResponse
import com.example.models.CreateIssueRequest
import com.example.models.Issue
import com.example.models.IssuePriority
import com.example.models.IssueStatsResponse
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import com.example.repository.IssueRepository

class IssueService(private val repository: IssueRepository) {

    fun getIssues(status: IssueStatus? = null, priority: IssuePriority? = null): List<Issue> {
        return repository.getAll(status, priority)
    }

    fun getIssueById(id: Int): Issue {
        require(id > 0) { "Invalid issue id: '$id'. Issue ID must be a positive integer." }
        return repository.getById(id)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun createIssue(request: CreateIssueRequest): Issue {
        require(request.title.isNotBlank()) { "title must not be blank" }
        return repository.create(request.copy(title = request.title.trim()))
    }

    fun updateIssue(id: Int, request: UpdateIssueRequest): Issue {
        require(id > 0) { "Invalid issue id: '$id'. Issue ID must be a positive integer." }
        if (request.title != null) {
            require(request.title.isNotBlank()) { "title must not be blank" }
        }
        val trimmedRequest = if (request.title != null) {
            request.copy(title = request.title.trim())
        } else {
            request
        }
        return repository.update(id, trimmedRequest)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun updateStatus(id: Int, status: IssueStatus): Issue {
        require(id > 0) { "Invalid issue id: '$id'. Issue ID must be a positive integer." }
        return repository.updateStatus(id, status)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun updatePriority(id: Int, priority: IssuePriority): Issue {
        require(id > 0) { "Invalid issue id: '$id'. Issue ID must be a positive integer." }
        return repository.updatePriority(id, priority)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun getStats(): IssueStatsResponse {
        return repository.getStats()
    }

    fun duplicateIssue(id: Int): Issue {
        require(id > 0) { "Invalid issue id: '$id'. Issue ID must be a positive integer." }
        return repository.duplicate(id)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun deleteClosedIssues(): BulkDeleteResponse {
        val count = repository.deleteClosed()
        return BulkDeleteResponse(
            deletedCount = count,
            message = "Successfully deleted $count closed issue(s)."
        )
    }

    fun deleteIssue(id: Int) {
        require(id > 0) { "Invalid issue id: '$id'. Issue ID must be a positive integer." }
        val deleted = repository.delete(id)
        if (!deleted) {
            throw NoSuchElementException("Issue with id $id not found")
        }
    }
}

package com.example.service

import com.example.models.CreateIssueRequest
import com.example.models.Issue
import com.example.models.IssuePriority
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import com.example.repository.IssueRepository

class IssueService(private val repository: IssueRepository) {

    fun getIssues(status: IssueStatus? = null, priority: IssuePriority? = null): List<Issue> {
        return repository.getAll(status, priority)
    }

    fun getIssueById(id: Int): Issue {
        require(id > 0) { "Invalid issue id: $id" }
        return repository.getById(id)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun createIssue(request: CreateIssueRequest): Issue {
        require(request.title.isNotBlank()) { "title must not be blank" }
        return repository.create(request.copy(title = request.title.trim()))
    }

    fun updateIssue(id: Int, request: UpdateIssueRequest): Issue {
        require(id > 0) { "Invalid issue id: $id" }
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
        require(id > 0) { "Invalid issue id: $id" }
        return repository.updateStatus(id, status)
            ?: throw NoSuchElementException("Issue with id $id not found")
    }

    fun deleteIssue(id: Int) {
        require(id > 0) { "Invalid issue id: $id" }
        val deleted = repository.delete(id)
        if (!deleted) {
            throw NoSuchElementException("Issue with id $id not found")
        }
    }
}

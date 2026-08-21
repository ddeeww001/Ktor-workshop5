package com.example.models

import kotlinx.serialization.Serializable

@Serializable
enum class IssueStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}

@Serializable
enum class IssuePriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

@Serializable
data class Issue(
    val id: Int,
    val title: String,
    val description: String = "",
    val status: IssueStatus = IssueStatus.OPEN,
    val priority: IssuePriority = IssuePriority.MEDIUM,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class CreateIssueRequest(
    val title: String,
    val description: String = "",
    val priority: IssuePriority = IssuePriority.MEDIUM,
    val status: IssueStatus = IssueStatus.OPEN
)

@Serializable
data class UpdateIssueRequest(
    val title: String? = null,
    val description: String? = null,
    val status: IssueStatus? = null,
    val priority: IssuePriority? = null
)

@Serializable
data class UpdateStatusRequest(
    val status: IssueStatus
)

@Serializable
data class UpdatePriorityRequest(
    val priority: IssuePriority
)

@Serializable
data class IssueStatsResponse(
    val totalIssues: Int,
    val byStatus: Map<IssueStatus, Int>,
    val byPriority: Map<IssuePriority, Int>
)

@Serializable
data class BulkDeleteResponse(
    val deletedCount: Int,
    val message: String
)

@Serializable
data class ErrorResponse(
    val error: String
)

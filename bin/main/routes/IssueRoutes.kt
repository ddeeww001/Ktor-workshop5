package com.example.routes

import com.example.models.CreateIssueRequest
import com.example.models.IssuePriority
import com.example.models.IssueStatus
import com.example.models.UpdateIssueRequest
import com.example.models.UpdateStatusRequest
import com.example.service.IssueService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.issueRoutes(issueService: IssueService) {
    route("/issues") {
        get {
            val statusParam = call.request.queryParameters["status"]
            val priorityParam = call.request.queryParameters["priority"]

            val status = parseStatus(statusParam)
            val priority = parsePriority(priorityParam)

            val issues = issueService.getIssues(status, priority)
            call.respond(HttpStatusCode.OK, issues)
        }

        post {
            val request = call.receive<CreateIssueRequest>()
            val created = issueService.createIssue(request)
            call.respond(HttpStatusCode.Created, created)
        }

        get("/{id}") {
            val id = parseId(call.parameters["id"])
            val issue = issueService.getIssueById(id)
            call.respond(HttpStatusCode.OK, issue)
        }

        put("/{id}") {
            val id = parseId(call.parameters["id"])
            val request = call.receive<UpdateIssueRequest>()
            val updated = issueService.updateIssue(id, request)
            call.respond(HttpStatusCode.OK, updated)
        }

        put("/{id}/status") {
            val id = parseId(call.parameters["id"])
            val request = call.receive<UpdateStatusRequest>()
            val updated = issueService.updateStatus(id, request.status)
            call.respond(HttpStatusCode.OK, updated)
        }

        delete("/{id}") {
            val id = parseId(call.parameters["id"])
            issueService.deleteIssue(id)
            call.respond(HttpStatusCode.NoContent)
        }
    }
}

private fun parseStatus(value: String?): IssueStatus? {
    if (value.isNullOrBlank()) return null
    return try {
        IssueStatus.valueOf(value.trim().uppercase())
    } catch (e: IllegalArgumentException) {
        throw IllegalArgumentException("Invalid status: '$value'. Allowed values: ${IssueStatus.entries.joinToString()}")
    }
}

private fun parsePriority(value: String?): IssuePriority? {
    if (value.isNullOrBlank()) return null
    return try {
        IssuePriority.valueOf(value.trim().uppercase())
    } catch (e: IllegalArgumentException) {
        throw IllegalArgumentException("Invalid priority: '$value'. Allowed values: ${IssuePriority.entries.joinToString()}")
    }
}

private fun parseId(idStr: String?): Int {
    return idStr?.toIntOrNull()?.takeIf { it > 0 }
        ?: throw IllegalArgumentException("Invalid issue id: '$idStr'")
}

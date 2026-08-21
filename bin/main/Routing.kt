package com.example

import com.example.repository.InMemoryIssueRepository
import com.example.repository.IssueRepository
import com.example.routes.issueRoutes
import com.example.service.IssueService
import io.ktor.server.application.Application
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

fun Application.configureRouting(
    issueRepository: IssueRepository = InMemoryIssueRepository()
) {
    val issueService = IssueService(issueRepository)
    routing {
        get("/") {
            call.respondText("Simple Issue Tracker API is running!")
        }
        issueRoutes(issueService)
    }
}
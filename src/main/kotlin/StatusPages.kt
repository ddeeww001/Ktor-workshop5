package com.example

import com.example.models.ErrorResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import kotlinx.serialization.SerializationException

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(cause.message ?: "Invalid request parameters or payload.")
            )
        }
        exception<NoSuchElementException> { call, cause ->
            call.respond(
                HttpStatusCode.NotFound,
                ErrorResponse(cause.message ?: "Requested resource was not found.")
            )
        }
        exception<SerializationException> { call, cause ->
            val rawMsg = cause.message ?: ""
            val detail = when {
                rawMsg.contains("missing", ignoreCase = true) -> {
                    val field = rawMsg.substringAfter("field '", "").substringBefore("'", "")
                    if (field.isNotBlank()) "Missing required field '$field'" else "Missing required fields in payload"
                }
                rawMsg.contains("enum", ignoreCase = true) -> "Invalid enum value in JSON payload"
                else -> "Malformed JSON syntax or data type mismatch"
            }
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse("Invalid request body: $detail. Please verify your JSON payload.")
            )
        }
        exception<BadRequestException> { call, cause ->
            val rootMsg = cause.cause?.message ?: cause.message ?: "Malformed request payload"
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse("Invalid request body: $rootMsg")
            )
        }
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse("Internal server error: ${cause.message ?: "An unexpected error occurred. Please try again later."}")
            )
        }
    }
}

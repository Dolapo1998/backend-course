package com.example.concurrent

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun main() {
    val service = DashboardService()

    embeddedServer(Netty, host = "127.0.0.1", port = 8080) {
        install(ContentNegotiation) { json() }
        routing { dashboardRoutes(service) }
    }.start(wait = true)
}

fun Route.dashboardRoutes(service: DashboardService) {
    get("/api/dashboard/{userId}") {
        val userId = call.parameters["userId"]?.toIntOrNull()?.takeIf { it > 0 }
        if (userId == null) {
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid user ID"))
            return@get
        }

        call.respond(service.getUserDashboard(userId))
    }
}
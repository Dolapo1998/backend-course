package com.example.lab10

import com.example.auth.InMemoryUserRepository
import com.example.auth.JwtAuth
import com.example.auth.authRoutes
import com.example.auth.courseUsers
import com.example.auth.jwtSecret
import com.example.database.DatabaseFactory
import com.example.repositories.InMemoryTaskRepository
import com.example.repositories.PostgresTaskRepository
import com.example.services.TaskService
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun main() {
    val auth = JwtAuth(jwtSecret(), InMemoryUserRepository(courseUsers()))
    val host = System.getenv("HTTP_HOST") ?: "127.0.0.1"
    val port = System.getenv("PORT")?.toInt() ?: 8080

    if (System.getenv("DATABASE_URL").isNullOrBlank()) {
        embeddedServer(Netty, host = host, port = port) {
            authenticatedTaskModule(TaskService(InMemoryTaskRepository()), auth)
        }.start(wait = true)
    } else {
        DatabaseFactory.createDataSource().use { dataSource ->
            val repository = PostgresTaskRepository(DatabaseFactory.init(dataSource))
            embeddedServer(Netty, host = host, port = port) {
                authenticatedTaskModule(TaskService(repository), auth)
            }.start(wait = true)
        }
    }
}

fun Application.authenticatedTaskModule(service: TaskService, auth: JwtAuth) {
    install(ContentNegotiation) { json() }
    install(StatusPages) {
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid request body"))
        }
    }
    auth.installIn(this)

    routing {
        get("/health") { call.respond(mapOf("status" to "UP")) }
        authRoutes(auth)
        authenticate("task-jwt") {
            securedTaskRoutes(service)
        }
    }
}
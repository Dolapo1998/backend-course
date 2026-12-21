package com.example

import com.example.database.DatabaseFactory
import com.example.repositories.PostgresTaskRepository
import com.example.routes.taskRoutes
import com.example.services.TaskService
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*

fun main() {
    DatabaseFactory.createDataSource().use { dataSource ->
        val database = DatabaseFactory.init(dataSource)
        val service = TaskService(PostgresTaskRepository(database))

        println("Connected to PostgreSQL.")

        embeddedServer(Netty, host = "127.0.0.1", port = 8080) {
            install(ContentNegotiation) { json() }
            routing { taskRoutes(service) }
        }.start(wait = true)
    }
}
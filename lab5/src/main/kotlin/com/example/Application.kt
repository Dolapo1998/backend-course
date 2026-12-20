package com.example

import com.example.repositories.InMemoryBookRepository
import com.example.routes.bookRoutes
import com.example.services.BookService
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json

fun main() {
    val repository = InMemoryBookRepository()
    val service = BookService(repository)

    embeddedServer(Netty, host = "127.0.0.1", port = 8080) {
        install(ContentNegotiation) {
            json(Json { encodeDefaults = true })
        }

        routing {
            bookRoutes(service)
        }
    }.start(wait = true)
}
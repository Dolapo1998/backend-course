package com.example

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

@Serializable
data class Message(val id: Int, val text: String, val author: String)

@Serializable
data class CreateMessageRequest(val text: String, val author: String)

fun main() {
    embeddedServer(Netty, host = "127.0.0.1", port = 8080, module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    val messages = CopyOnWriteArrayList(
        listOf(
            Message(1, "Hello, World!", "System"),
            Message(2, "Welcome to Ktor", "System")
        )
    )
    val nextId = AtomicInteger(3)

    install(ContentNegotiation) {
        json()
    }

    routing {
        get("/") {
            call.respondText("Hello, Ktor!")
        }

        get("/health") {
            call.respond(mapOf("status" to "UP"))
        }

        route("/api/messages") {
            get {
                call.respond(messages.toList())
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid ID"))
                    return@get
                }

                val message = messages.find { it.id == id }
                if (message == null) {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Message not found"))
                } else {
                    call.respond(message)
                }
            }

            post {
                val request = call.receive<CreateMessageRequest>()
                val message = Message(nextId.getAndIncrement(), request.text, request.author)
                messages.add(message)
                call.respond(HttpStatusCode.Created, message)
            }
        }
    }
}
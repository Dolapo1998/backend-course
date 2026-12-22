package com.example.routes

import com.example.models.Task
import com.example.repositories.InMemoryTaskRepository
import com.example.services.TaskService
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TaskRoutesTest {
    @Test
    fun listsAnEmptyRepository() = testApplication {
        configureRoutes()

        val response = client.get("/api/tasks")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(emptyList(), Json.decodeFromString<List<Task>>(response.bodyAsText()))
    }

    @Test
    fun createsAndFetchesATask() = testApplication {
        configureRoutes()

        val response = client.post("/api/tasks") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Test API","priority":4}""")
        }
        assertEquals(HttpStatusCode.Created, response.status)
        val task = Json.decodeFromString<Task>(response.bodyAsText())
        assertEquals("Test API", task.title)
        assertEquals(4, task.priority)

        val fetched = client.get("/api/tasks/${task.id}")
        assertEquals(HttpStatusCode.OK, fetched.status)
        assertEquals(task, Json.decodeFromString<Task>(fetched.bodyAsText()))
    }

    @Test
    fun returnsValidationErrors() = testApplication {
        configureRoutes()

        val response = client.post("/api/tasks") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"","priority":6}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val errors = Json.parseToJsonElement(response.bodyAsText())
            .jsonObject.getValue("errors").jsonArray
        assertEquals(setOf("title", "priority"), errors.map {
            it.jsonObject.getValue("field").jsonPrimitive.content
        }.toSet())
    }

    @Test
    fun reportsMissingAndInvalidIds() = testApplication {
        configureRoutes()

        assertEquals(HttpStatusCode.NotFound, client.get("/api/tasks/99").status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/api/tasks/abc").status)
    }

    @Test
    fun updatesAndDeletesATask() = testApplication {
        val repository = InMemoryTaskRepository()
        val task = repository.create("Old title", "", 3)
        configureRoutes(repository)
        val path = "/api/tasks/${task.id}"

        val updated = client.put(path) {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"New title","priority":5}""")
        }
        assertEquals(HttpStatusCode.OK, updated.status)
        assertEquals("New title", Json.decodeFromString<Task>(updated.bodyAsText()).title)
        assertEquals(HttpStatusCode.NoContent, client.delete(path).status)
        assertEquals(HttpStatusCode.NotFound, client.get(path).status)
    }

    @Test
    fun togglesCompletionAndFiltersTasks() = testApplication {
        val repository = InMemoryTaskRepository()
        val task = repository.create("Important task", "", 5)
        val lowPriority = repository.create("Low priority task", "", 1)
        configureRoutes(repository)

        val toggled = client.patch("/api/tasks/${task.id}/toggle")
        assertEquals(HttpStatusCode.OK, toggled.status)
        assertTrue(Json.decodeFromString<Task>(toggled.bodyAsText()).completed)

        val expectedIds = listOf(
            "completed" to task.id,
            "pending" to lowPriority.id,
            "high-priority" to task.id
        )
        for ((filter, expectedId) in expectedIds) {
            val response = client.get("/api/tasks/$filter")
            assertEquals(HttpStatusCode.OK, response.status)
            val tasks = Json.decodeFromString<List<Task>>(response.bodyAsText())
            assertEquals(listOf(expectedId), tasks.map { it.id })
        }
    }

    private fun ApplicationTestBuilder.configureRoutes(
        repository: InMemoryTaskRepository = InMemoryTaskRepository()
    ) {
        application {
            install(ContentNegotiation) { json() }
            routing { taskRoutes(TaskService(repository)) }
        }
    }
}
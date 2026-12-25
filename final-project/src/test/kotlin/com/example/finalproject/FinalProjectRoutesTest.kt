package com.example.finalproject

import com.example.auth.AuthUser
import com.example.auth.InMemoryUserRepository
import com.example.auth.JwtAuth
import com.example.auth.LoginResponse
import com.example.auth.Role
import com.example.lab12.CacheStats
import com.example.lab12.CachedTaskRepository
import com.example.lab12.monitoredTaskModule
import com.example.models.Task
import com.example.repositories.InMemoryTaskRepository
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import org.mindrot.jbcrypt.BCrypt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FinalProjectRoutesTest {
    @Test
    fun publicHealthReportsUp() = testApplication {
        configure()

        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("UP"))
    }

    @Test
    fun rejectsAnonymousTaskRequests() = testApplication {
        configure()

        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/tasks").status)
    }

    @Test
    fun createsTaskAndCachesReads() = testApplication {
        configure()
        val token = tokenFor("alice")

        val created = client.post("/api/tasks") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Prepare assignment","priority":5}""")
        }
        assertEquals(HttpStatusCode.Created, created.status)
        val task = Json.decodeFromString<Task>(created.bodyAsText())

        repeat(2) {
            val response = client.get("/api/tasks/${task.id}") { bearerAuth(token) }
            assertEquals(HttpStatusCode.OK, response.status)
        }

        val response = client.get("/metrics/cache") { bearerAuth(token) }
        assertEquals(HttpStatusCode.OK, response.status)
        val stats = Json.decodeFromString<CacheStats>(response.bodyAsText())
        assertEquals(1L, stats.hitCount)
        assertEquals(1L, stats.missCount)
    }

    @Test
    fun validatesAndAttachesLabels() = testApplication {
        val tasks = InMemoryTaskRepository()
        val task = tasks.create("Coursework", "", 4)
        configure(tasks)
        val token = tokenFor("alice")

        val invalid = client.put("/api/labels/bad_name") { bearerAuth(token) }
        assertEquals(HttpStatusCode.BadRequest, invalid.status)

        val created = client.put("/api/labels/School") { bearerAuth(token) }
        assertEquals(HttpStatusCode.OK, created.status)
        val label = Json.decodeFromString<Label>(created.bodyAsText())
        assertEquals("school", label.name)

        val path = "/api/tasks/${task.id}/labels"
        repeat(2) {
            val result = client.put("$path/${label.id}") { bearerAuth(token) }
            assertEquals(HttpStatusCode.NoContent, result.status)
        }

        val response = client.get(path) { bearerAuth(token) }
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf(label), Json.decodeFromString<List<Label>>(response.bodyAsText()))
    }

    @Test
    fun restrictsDeletionToAdministrators() = testApplication {
        val tasks = InMemoryTaskRepository()
        val task = tasks.create("Test deletion", "", 3)
        configure(tasks)
        val path = "/api/tasks/${task.id}"
        val alice = tokenFor("alice")
        val admin = tokenFor("admin")

        assertEquals(HttpStatusCode.Forbidden, client.delete(path) { bearerAuth(alice) }.status)
        assertEquals(HttpStatusCode.NoContent, client.delete(path) { bearerAuth(admin) }.status)
        assertEquals(HttpStatusCode.NotFound, client.get(path) { bearerAuth(admin) }.status)
    }

    private fun ApplicationTestBuilder.configure(
        tasks: InMemoryTaskRepository = InMemoryTaskRepository()
    ) {
        val hash = BCrypt.hashpw("local-test-password", BCrypt.gensalt(4))
        val users = InMemoryUserRepository(listOf(
            AuthUser(1, "admin", hash, Role.ADMIN),
            AuthUser(2, "alice", hash, Role.USER)
        ))
        val auth = JwtAuth("unit-tests-only-key-with-32-bytes", users)

        application {
            monitoredTaskModule(CachedTaskRepository(tasks), auth, { true }) {
                labelRoutes(LabelService(TestLabelRepository(tasks)))
            }
        }
    }

    private suspend fun ApplicationTestBuilder.tokenFor(username: String): String {
        val response = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"$username","password":"local-test-password"}""")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        return Json.decodeFromString<LoginResponse>(response.bodyAsText()).token
    }

    private class TestLabelRepository(private val tasks: InMemoryTaskRepository) : LabelRepository {
        private val labels = mutableListOf<Label>()
        private val taskLabels = mutableMapOf<Int, MutableSet<Int>>()

        override fun list(): List<Label> = labels.toList()

        override fun getOrCreate(name: String): Label =
            labels.firstOrNull { it.name == name }
                ?: Label(labels.size + 1, name).also { labels.add(it) }

        override fun listForTask(taskId: Int): List<Label>? {
            tasks.findById(taskId) ?: return null
            return labels.filter { it.id in taskLabels[taskId].orEmpty() }
        }

        override fun attach(taskId: Int, labelId: Int): Boolean {
            if (tasks.findById(taskId) == null || labels.none { it.id == labelId }) return false
            taskLabels.getOrPut(taskId) { mutableSetOf() }.add(labelId)
            return true
        }
    }
}
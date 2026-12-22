package com.example.lab10

import com.example.auth.AuthUser
import com.example.auth.InMemoryUserRepository
import com.example.auth.JwtAuth
import com.example.auth.LoginResponse
import com.example.auth.Role
import com.example.repositories.InMemoryTaskRepository
import com.example.services.TaskService
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import org.mindrot.jbcrypt.BCrypt
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthRoutesTest {
    @Test
    fun rejectsMissingToken() = testApplication {
        configure()
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/tasks").status)
    }

    @Test
    fun rejectsIncorrectPassword() = testApplication {
        configure()
        assertEquals(HttpStatusCode.Unauthorized, login("alice", "wrong-password").status)
    }

    @Test
    fun acceptsValidLoginAndEnforcesAdminDelete() = testApplication {
        val repository = InMemoryTaskRepository()
        val task = repository.create("Delete test", "", 3)
        configure(repository)

        val alice = tokenFor("alice")
        val admin = tokenFor("admin")
        assertEquals(HttpStatusCode.OK, client.get("/api/tasks") { bearerAuth(alice) }.status)

        val path = "/api/tasks/${task.id}"
        assertEquals(HttpStatusCode.Forbidden, client.delete(path) { bearerAuth(alice) }.status)
        assertEquals(HttpStatusCode.NoContent, client.delete(path) { bearerAuth(admin) }.status)
        assertEquals(HttpStatusCode.NotFound, client.get(path) { bearerAuth(alice) }.status)
    }

    private suspend fun ApplicationTestBuilder.tokenFor(username: String): String {
        val response = login(username, "local-test-password")
        assertEquals(HttpStatusCode.OK, response.status)
        return Json.decodeFromString<LoginResponse>(response.bodyAsText()).token
    }

    private suspend fun ApplicationTestBuilder.login(username: String, password: String) =
        client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"$username","password":"$password"}""")
        }

    private fun ApplicationTestBuilder.configure(
        repository: InMemoryTaskRepository = InMemoryTaskRepository()
    ) {
        val hash = BCrypt.hashpw("local-test-password", BCrypt.gensalt(4))
        val users = InMemoryUserRepository(listOf(
            AuthUser(1, "admin", hash, Role.ADMIN),
            AuthUser(2, "alice", hash, Role.USER)
        ))

        application {
            authenticatedTaskModule(
                TaskService(repository),
                JwtAuth("unit-tests-only-key-with-32-bytes", users)
            )
        }
    }
}
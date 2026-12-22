package com.example.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.mindrot.jbcrypt.BCrypt
import java.time.Instant
import java.util.Date

data class SessionUser(val id: Int, val username: String, val role: Role) : Principal

class JwtAuth(secret: String, private val users: UserRepository) {
    init {
        require(secret.encodeToByteArray().size >= 32) {
            "JWT_SECRET must be at least 32 UTF-8 bytes."
        }
    }

    private val algorithm = Algorithm.HMAC256(secret)
    private val issuer = "task-manager"
    private val audience = "task-manager-users"
    private val dummyHash = BCrypt.hashpw("dummy-password", BCrypt.gensalt())

    fun installIn(application: Application) {
        application.install(Authentication) {
            jwt("task-jwt") {
                realm = "Task Manager API"
                verifier(
                    JWT.require(algorithm)
                        .withIssuer(issuer)
                        .withAudience(audience)
                        .withClaimPresence("exp")
                        .build()
                )
                validate { credential ->
                    val id = credential.payload.subject?.toIntOrNull() ?: return@validate null
                    withContext(Dispatchers.IO) {
                        users.findById(id)?.let { SessionUser(it.id, it.username, it.role) }
                    }
                }
                challenge { _, _ ->
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        mapOf("error" to "Valid bearer token required")
                    )
                }
            }
        }
    }

    suspend fun login(username: String, password: String): LoginResponse? {
        if (password.isBlank() || password.encodeToByteArray().size > 72) return null

        return withContext(Dispatchers.IO) {
            val user = users.findByUsername(username)
            val correct = BCrypt.checkpw(password, user?.passwordHash ?: dummyHash)
            if (user == null || !correct) return@withContext null

            val token = JWT.create()
                .withIssuer(issuer)
                .withAudience(audience)
                .withSubject(user.id.toString())
                .withClaim("username", user.username)
                .withClaim("role", user.role.name)
                .withExpiresAt(Date.from(Instant.now().plusSeconds(3600)))
                .sign(algorithm)

            LoginResponse(token, user.username, user.role.name)
        }
    }
}

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class LoginResponse(val token: String, val username: String, val role: String)

fun Route.authRoutes(auth: JwtAuth) {
    post("/api/auth/login") {
        val request = call.receive<LoginRequest>()
        val response = auth.login(request.username, request.password)

        if (response == null) {
            call.respond(
                HttpStatusCode.Unauthorized,
                mapOf("error" to "Invalid username or password")
            )
        } else {
            call.respond(response)
        }
    }
}

fun jwtSecret(): String = requireNotNull(System.getenv("JWT_SECRET")) {
    "Set JWT_SECRET before starting the API."
}
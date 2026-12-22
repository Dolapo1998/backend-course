package com.example.auth

import org.mindrot.jbcrypt.BCrypt

enum class Role { ADMIN, USER }

data class AuthUser(
    val id: Int,
    val username: String,
    val passwordHash: String,
    val role: Role
)

interface UserRepository {
    fun findByUsername(username: String): AuthUser?
    fun findById(id: Int): AuthUser?
}

class InMemoryUserRepository(private val users: List<AuthUser>) : UserRepository {
    override fun findByUsername(username: String) = users.find { it.username == username }
    override fun findById(id: Int) = users.find { it.id == id }
}

fun courseUsers(): List<AuthUser> = listOf(
    courseUser(1, "admin", Role.ADMIN, "ADMIN_PASSWORD"),
    courseUser(2, "alice", Role.USER, "ALICE_PASSWORD")
)

private fun courseUser(id: Int, username: String, role: Role, envName: String): AuthUser {
    val password = requireNotNull(System.getenv(envName)) {
        "Set $envName before starting the API."
    }
    require(password.isNotBlank() && password.encodeToByteArray().size <= 72) {
        "$envName must contain 1 to 72 UTF-8 bytes."
    }
    return AuthUser(id, username, BCrypt.hashpw(password, BCrypt.gensalt()), role)
}
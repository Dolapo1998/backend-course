package com.example.finalproject

import com.example.auth.AuthUser
import com.example.auth.Role
import com.example.auth.UserRepository
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction

object Users : Table("users") {
    val id = integer("id")
    val username = varchar("username", 50).uniqueIndex()
    val passwordHash = varchar("password_hash", 60)
    val role = enumerationByName<Role>("role", 10)

    override val primaryKey = PrimaryKey(id)
}

class PostgresUserRepository(private val database: Database) : UserRepository {
    override fun findByUsername(username: String): AuthUser? = transaction(database) {
        Users.selectAll().where { Users.username eq username }.singleOrNull()?.toUser()
    }

    override fun findById(id: Int): AuthUser? = transaction(database) {
        Users.selectAll().where { Users.id eq id }.singleOrNull()?.toUser()
    }

    fun saveAccounts(accounts: List<AuthUser>) = transaction(database) {
        accounts.forEach { user ->
            Users.upsert(Users.id) {
                it[id] = user.id
                it[username] = user.username
                it[passwordHash] = user.passwordHash
                it[role] = user.role
            }
        }
    }

    private fun ResultRow.toUser() = AuthUser(
        this[Users.id],
        this[Users.username],
        this[Users.passwordHash],
        this[Users.role]
    )
}
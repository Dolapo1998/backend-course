package com.example.finalproject

import com.example.auth.JwtAuth
import com.example.auth.courseUsers
import com.example.auth.jwtSecret
import com.example.database.DatabaseFactory
import com.example.lab12.CachedTaskRepository
import com.example.lab12.monitoredTaskModule
import com.example.repositories.PostgresTaskRepository
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

fun main() {
    val initialUsers = courseUsers()
    val secret = jwtSecret()
    val host = System.getenv("HTTP_HOST") ?: "127.0.0.1"
    val port = System.getenv("PORT")?.toInt() ?: 8080

    DatabaseFactory.createDataSource().use { dataSource ->
        val database = DatabaseFactory.init(dataSource)
        transaction(database) { SchemaUtils.create(Users, Labels, TaskLabels) }

        val users = PostgresUserRepository(database)
        users.saveAccounts(initialUsers)
        val auth = JwtAuth(secret, users)
        val cache = CachedTaskRepository(PostgresTaskRepository(database))
        val labels = LabelService(PostgresLabelRepository(database))

        embeddedServer(Netty, host = host, port = port) {
            monitoredTaskModule(cache, auth, databaseHealthy = {
                dataSource.connection.use { it.isValid(2) }
            }) {
                labelRoutes(labels)
            }
        }.start(wait = true)
    }
}
package com.example.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

object DatabaseFactory {
    fun createDataSource(): HikariDataSource {
        val config = HikariConfig().apply {
            jdbcUrl = System.getenv("DATABASE_URL")
                ?: "jdbc:postgresql://127.0.0.1:5432/taskmanager"
            username = System.getenv("DATABASE_USER") ?: "postgres"
            password = requireNotNull(System.getenv("DATABASE_PASSWORD")) {
                "Set DATABASE_PASSWORD before starting Lab 7."
            }
            maximumPoolSize = 5
        }

        return HikariDataSource(config)
    }

    fun init(dataSource: HikariDataSource): Database {
        val database = Database.connect(dataSource)
        transaction(database) {
            SchemaUtils.create(Tasks)
        }
        return database
    }
}
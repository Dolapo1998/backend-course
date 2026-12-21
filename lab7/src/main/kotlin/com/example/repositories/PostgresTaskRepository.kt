package com.example.repositories

import com.example.database.Tasks
import com.example.models.Task
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

class PostgresTaskRepository(private val database: Database) : TaskRepository {
    override fun findAll(): List<Task> = transaction(database) {
        Tasks.selectAll()
            .orderBy(Tasks.createdAt to SortOrder.DESC, Tasks.id to SortOrder.DESC)
            .map { it.toTask() }
    }

    override fun findById(id: Int): Task? = transaction(database) {
        findRow(id)?.toTask()
    }

    override fun create(title: String, description: String, priority: Int): Task =
        transaction(database) {
            val id = Tasks.insert {
                it[Tasks.title] = title
                it[Tasks.description] = description
                it[Tasks.priority] = priority
            }[Tasks.id]

            checkNotNull(findRow(id)).toTask()
        }

    override fun update(id: Int, title: String, description: String, priority: Int): Task? =
        transaction(database) {
            val changed = Tasks.update({ Tasks.id eq id }) {
                it[Tasks.title] = title
                it[Tasks.description] = description
                it[Tasks.priority] = priority
            }

            if (changed == 0) null else findRow(id)?.toTask()
        }

    override fun toggleCompleted(id: Int): Task? = transaction(database) {
        val row = Tasks.selectAll()
            .where { Tasks.id eq id }
            .forUpdate()
            .singleOrNull() ?: return@transaction null

        val completed = !row[Tasks.completed]
        Tasks.update({ Tasks.id eq id }) {
            it[Tasks.completed] = completed
        }

        row.toTask().copy(completed = completed)
    }

    override fun delete(id: Int): Boolean = transaction(database) {
        Tasks.deleteWhere { Tasks.id eq id } > 0
    }

    override fun findByCompleted(completed: Boolean): List<Task> = transaction(database) {
        Tasks.selectAll().where { Tasks.completed eq completed }.map { it.toTask() }
    }

    override fun findByPriorityGreaterThan(priority: Int): List<Task> = transaction(database) {
        Tasks.selectAll().where { Tasks.priority greater priority }.map { it.toTask() }
    }

    private fun findRow(id: Int): ResultRow? =
        Tasks.selectAll().where { Tasks.id eq id }.singleOrNull()

    private fun ResultRow.toTask() = Task(
        id = this[Tasks.id],
        title = this[Tasks.title],
        description = this[Tasks.description].orEmpty(),
        completed = this[Tasks.completed],
        priority = this[Tasks.priority],
        createdAt = this[Tasks.createdAt].toString()
    )
}
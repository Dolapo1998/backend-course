package com.example.finalproject

import com.example.database.Tasks
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

object Labels : Table("labels") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 48).uniqueIndex()

    override val primaryKey = PrimaryKey(id)
}

object TaskLabels : Table("task_labels") {
    val taskId = reference("task_id", Tasks.id, onDelete = ReferenceOption.CASCADE)
    val labelId = reference("label_id", Labels.id, onDelete = ReferenceOption.CASCADE)

    override val primaryKey = PrimaryKey(taskId, labelId)
}

class PostgresLabelRepository(private val database: Database) : LabelRepository {
    override fun list(): List<Label> = transaction(database) {
        Labels.selectAll().orderBy(Labels.name).map { it.toLabel() }
    }

    override fun getOrCreate(name: String): Label = transaction(database) {
        Labels.insertIgnore { it[Labels.name] = name }
        Labels.selectAll().where { Labels.name eq name }.single().toLabel()
    }

    override fun listForTask(taskId: Int): List<Label>? = transaction(database) {
        if (Tasks.selectAll().where { Tasks.id eq taskId }.forUpdate().empty()) return@transaction null

        (TaskLabels innerJoin Labels).selectAll()
            .where { TaskLabels.taskId eq taskId }
            .orderBy(Labels.name)
            .map { it.toLabel() }
    }

    override fun attach(taskId: Int, labelId: Int): Boolean = transaction(database) {
        if (Tasks.selectAll().where { Tasks.id eq taskId }.forUpdate().empty()) return@transaction false
        if (Labels.selectAll().where { Labels.id eq labelId }.empty()) return@transaction false

        TaskLabels.insertIgnore {
            it[TaskLabels.taskId] = taskId
            it[TaskLabels.labelId] = labelId
        }
        true
    }

    private fun ResultRow.toLabel() = Label(this[Labels.id], this[Labels.name])
}
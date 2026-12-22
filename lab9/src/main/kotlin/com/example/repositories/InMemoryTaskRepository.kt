package com.example.repositories

import com.example.models.Task
import java.time.Instant

class InMemoryTaskRepository : TaskRepository {
    private val tasks = linkedMapOf<Int, Task>()
    private var nextId = 1

    @Synchronized
    override fun findAll(): List<Task> = tasks.values.toList().asReversed()

    @Synchronized
    override fun findById(id: Int): Task? = tasks[id]

    @Synchronized
    override fun create(title: String, description: String, priority: Int): Task {
        val task = Task(nextId++, title, description, false, priority, Instant.now().toString())
        tasks[task.id] = task
        return task
    }

    @Synchronized
    override fun update(id: Int, title: String, description: String, priority: Int): Task? {
        val task = tasks[id] ?: return null
        return task.copy(title = title, description = description, priority = priority)
            .also { tasks[id] = it }
    }

    @Synchronized
    override fun toggleCompleted(id: Int): Task? {
        val task = tasks[id] ?: return null
        return task.copy(completed = !task.completed).also { tasks[id] = it }
    }

    @Synchronized
    override fun delete(id: Int): Boolean = tasks.remove(id) != null

    @Synchronized
    override fun findByCompleted(completed: Boolean): List<Task> =
        tasks.values.filter { it.completed == completed }

    @Synchronized
    override fun findByPriorityGreaterThan(priority: Int): List<Task> =
        tasks.values.filter { it.priority > priority }
}
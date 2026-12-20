package com.example.repositories

import com.example.models.Task
import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Repository
class InMemoryTaskRepository {
    private val tasks = ConcurrentHashMap<Long, Task>()
    private val nextId = AtomicLong(1)

    fun findAll(): List<Task> = tasks.values.toList()

    fun findById(id: Long): Task? = tasks[id]

    fun create(title: String, description: String, priority: Int): Task {
        val id = nextId.getAndIncrement()
        val task = Task(
            id = id,
            title = title,
            description = description,
            priority = priority
        )
        tasks[id] = task
        return task
    }

    fun update(id: Long, title: String, description: String, priority: Int): Task? =
        tasks.computeIfPresent(id) { _, task ->
            task.copy(title = title, description = description, priority = priority)
        }

    fun toggleCompleted(id: Long): Task? =
        tasks.computeIfPresent(id) { _, task ->
            task.copy(completed = !task.completed)
        }

    fun delete(id: Long): Boolean = tasks.remove(id) != null

    fun findByCompleted(completed: Boolean): List<Task> =
        tasks.values.filter { it.completed == completed }

    fun findByPriorityGreaterThan(priority: Int): List<Task> =
        tasks.values.filter { it.priority > priority }
}
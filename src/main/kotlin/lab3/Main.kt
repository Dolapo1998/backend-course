package org.example.lab3

import org.example.Task
import org.example.TaskRepository
import org.example.TaskResult
import org.example.TaskService

fun main() {
    val service = TaskService(TaskRepository())

    println("Task Manager")
    while (true) {
        println()
        println("1. List all tasks")
        println("2. Create task")
        println("3. Toggle task completion")
        println("4. Delete task")
        println("5. Search tasks")
        println("6. Show statistics")
        println("0. Exit")
        print("Choose an option: ")

        when (readlnOrNull()?.trim() ?: return) {
            "1" -> printTasks(service.getAllTasks())
            "2" -> {
                print("Title: ")
                val title = readlnOrNull() ?: return
                print("Description (optional): ")
                val description = readlnOrNull() ?: return
                print("Tags (comma-separated, optional): ")
                val tags = (readlnOrNull() ?: return)
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()

                showResult(service.createTask(title, description, tags), "Created")
            }
            "3" -> {
                val id = readTaskId() ?: continue
                showResult(service.toggleTask(id), "Updated")
            }
            "4" -> {
                val id = readTaskId() ?: continue
                println(if (service.deleteTask(id)) "Task deleted." else "Task not found.")
            }
            "5" -> {
                print("Search query: ")
                val query = readlnOrNull()?.trim() ?: return
                val matches = service.getAllTasks().filter {
                    it.title.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                }
                printTasks(matches)
            }
            "6" -> service.getStatistics().forEach { (name, count) ->
                println("$name: $count")
            }
            "0" -> {
                println("Goodbye!")
                return
            }
            else -> println("Invalid option. Choose a number from 0 to 6.")
        }
    }
}

private fun readTaskId(): Int? {
    print("Task ID: ")
    val id = readlnOrNull()?.trim()?.toIntOrNull()
    if (id == null) println("Enter a numeric task ID.")
    return id
}

private fun printTasks(tasks: List<Task>) {
    if (tasks.isEmpty()) println("No tasks found.")
    for (task in tasks) {
        val status = if (task.completed) "Done" else "Pending"
        println("${task.id}. ${task.title} [$status]")
        if (task.description.isNotBlank()) println("   ${task.description}")
        if (task.tags.isNotEmpty()) println("   Tags: ${task.tags.joinToString(", ")}")
    }
}

private fun showResult(result: TaskResult, action: String) {
    when (result) {
        is TaskResult.Success -> {
            val status = if (result.task.completed) "Done" else "Pending"
            println("$action task ${result.task.id}: ${result.task.title} [$status]")
        }
        is TaskResult.ValidationError -> result.errors.forEach { println(it) }
        is TaskResult.NotFound -> println(result.message)
    }
}
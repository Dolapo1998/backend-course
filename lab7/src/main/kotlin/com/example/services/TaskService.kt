package com.example.services

import com.example.models.CreateTaskRequest
import com.example.models.ServiceResult
import com.example.models.Task
import com.example.models.ValidationError
import com.example.repositories.TaskRepository

class TaskService(private val repository: TaskRepository) {
    fun getAllTasks(): List<Task> = repository.findAll()

    fun getTask(id: Int): ServiceResult<Task> =
        repository.findById(id)?.let { ServiceResult.Success(it) } ?: missingTask(id)

    fun createTask(request: CreateTaskRequest): ServiceResult<Task> {
        val errors = validate(request)
        if (errors.isNotEmpty()) return ServiceResult.ValidationFailure(errors)

        val task = repository.create(request.title, request.description, request.priority)
        return ServiceResult.Success(task)
    }

    fun updateTask(id: Int, request: CreateTaskRequest): ServiceResult<Task> {
        val errors = validate(request)
        if (errors.isNotEmpty()) return ServiceResult.ValidationFailure(errors)

        val task = repository.update(id, request.title, request.description, request.priority)
            ?: return missingTask(id)
        return ServiceResult.Success(task)
    }

    fun toggleTask(id: Int): ServiceResult<Task> =
        repository.toggleCompleted(id)?.let { ServiceResult.Success(it) } ?: missingTask(id)

    fun deleteTask(id: Int): ServiceResult<Unit> =
        if (repository.delete(id)) ServiceResult.Success(Unit) else missingTask(id)

    fun getCompletedTasks(): List<Task> = repository.findByCompleted(true)

    fun getPendingTasks(): List<Task> = repository.findByCompleted(false)

    fun getHighPriorityTasks(): List<Task> = repository.findByPriorityGreaterThan(3)

    private fun missingTask(id: Int) = ServiceResult.NotFound("Task with id $id not found")

    private fun validate(request: CreateTaskRequest): List<ValidationError> = buildList {
        if (request.title.isBlank()) add(ValidationError("title", "Title is required"))
        if (request.title.length > 100) add(ValidationError("title", "Title cannot exceed 100 characters"))
        if (request.description.length > 1000) {
            add(ValidationError("description", "Description cannot exceed 1000 characters"))
        }
        if (request.priority !in 1..5) add(ValidationError("priority", "Priority must be between 1 and 5"))
    }
}
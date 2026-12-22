package com.example.services

import com.example.models.CreateTaskRequest
import com.example.models.ServiceResult
import com.example.models.Task
import com.example.repositories.TaskRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TaskServiceTest {
    private val repository = mockk<TaskRepository>()
    private val service = TaskService(repository)
    private val task = Task(1, "Learn Kotlin", "Write tests", false, 3, "2026-01-01T00:00:00")
    private val request = CreateTaskRequest(task.title, task.description, task.priority)

    @Test
    fun createsValidTask() {
        every { repository.create(task.title, task.description, task.priority) } returns task

        assertEquals(ServiceResult.Success(task), service.createTask(request))
        verify(exactly = 1) { repository.create(task.title, task.description, task.priority) }
    }

    @Test
    fun rejectsBlankTitle() {
        assertValidationField("title", service.createTask(request.copy(title = " ")))
        verify(exactly = 0) { repository.create(any(), any(), any()) }
    }

    @Test
    fun rejectsOverlongTitle() {
        assertValidationField("title", service.createTask(request.copy(title = "a".repeat(101))))
    }

    @Test
    fun rejectsOverlongDescription() {
        assertValidationField(
            "description",
            service.updateTask(1, request.copy(description = "a".repeat(1001)))
        )
        verify(exactly = 0) { repository.update(any(), any(), any(), any()) }
    }

    @Test
    fun rejectsPriorityOutsideRange() {
        for (priority in listOf(0, 6)) {
            assertValidationField("priority", service.createTask(request.copy(priority = priority)))
        }
    }

    @Test
    fun returnsExistingTask() {
        every { repository.findById(1) } returns task

        assertEquals(ServiceResult.Success(task), service.getTask(1))
    }

    @Test
    fun reportsMissingTask() {
        every { repository.findById(9) } returns null

        assertIs<ServiceResult.NotFound>(service.getTask(9))
    }

    @Test
    fun reportsMissingTaskOnUpdate() {
        every { repository.update(9, task.title, task.description, task.priority) } returns null

        assertIs<ServiceResult.NotFound>(service.updateTask(9, request))
    }

    @Test
    fun deletesExistingTask() {
        every { repository.delete(1) } returns true

        assertEquals(ServiceResult.Success(Unit), service.deleteTask(1))
    }

    @Test
    fun reportsMissingTaskOnDelete() {
        every { repository.delete(9) } returns false

        assertIs<ServiceResult.NotFound>(service.deleteTask(9))
    }

    private fun assertValidationField(field: String, result: ServiceResult<Task>) {
        val failure = assertIs<ServiceResult.ValidationFailure>(result)
        assertEquals(listOf(field), failure.errors.map { it.field })
    }
}
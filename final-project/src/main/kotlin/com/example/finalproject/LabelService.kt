package com.example.finalproject

import com.example.models.ServiceResult
import com.example.models.ValidationError
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class Label(val id: Int, val name: String)

interface LabelRepository {
    fun list(): List<Label>
    fun getOrCreate(name: String): Label
    fun listForTask(taskId: Int): List<Label>?
    fun attach(taskId: Int, labelId: Int): Boolean
}

class LabelService(private val repository: LabelRepository) {
    fun list(): List<Label> = repository.list()

    fun getOrCreate(rawName: String): ServiceResult<Label> {
        val name = rawName.trim().lowercase(Locale.ROOT)
        if (!LABEL_NAME.matches(name)) {
            return ServiceResult.ValidationFailure(
                listOf(ValidationError("name", "Start with a letter or digit. Use up to 48 letters, digits, or hyphens."))
            )
        }
        return ServiceResult.Success(repository.getOrCreate(name))
    }

    fun listForTask(taskId: Int): ServiceResult<List<Label>> =
        repository.listForTask(taskId)?.let { ServiceResult.Success(it) }
            ?: ServiceResult.NotFound("Task with id $taskId not found")

    fun attach(taskId: Int, labelId: Int): ServiceResult<Unit> =
        if (repository.attach(taskId, labelId)) ServiceResult.Success(Unit)
        else ServiceResult.NotFound("Task or label not found")

    private companion object {
        val LABEL_NAME = Regex("[a-z0-9][a-z0-9-]{0,47}")
    }
}
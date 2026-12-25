package com.example.finalproject

import com.example.models.ServiceResult
import com.example.models.ValidationError
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

fun Route.labelRoutes(service: LabelService) {
    get("/api/labels") {
        call.respond(withContext(Dispatchers.IO) { service.list() })
    }

    put("/api/labels/{name}") {
        val name = call.parameters["name"].orEmpty()
        call.respondLabelResult(withContext(Dispatchers.IO) { service.getOrCreate(name) })
    }

    get("/api/tasks/{id}/labels") {
        val id = call.positiveId("id") ?: return@get
        call.respondLabelResult(withContext(Dispatchers.IO) { service.listForTask(id) })
    }

    put("/api/tasks/{id}/labels/{labelId}") {
        val taskId = call.positiveId("id") ?: return@put
        val labelId = call.positiveId("labelId") ?: return@put
        call.respondLabelResult(withContext(Dispatchers.IO) { service.attach(taskId, labelId) })
    }
}

private suspend fun ApplicationCall.positiveId(parameter: String): Int? {
    val id = parameters[parameter]?.toIntOrNull()?.takeIf { it > 0 }
    if (id == null) respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid $parameter"))
    return id
}

private suspend inline fun <reified T : Any> ApplicationCall.respondLabelResult(
    result: ServiceResult<T>
) {
    when (result) {
        is ServiceResult.Success -> {
            if (result.data === Unit) respond(HttpStatusCode.NoContent)
            else respond(result.data)
        }
        is ServiceResult.ValidationFailure ->
            respond(HttpStatusCode.BadRequest, LabelErrors(result.errors))
        is ServiceResult.NotFound ->
            respond(HttpStatusCode.NotFound, mapOf("error" to result.message))
    }
}

@Serializable
private data class LabelErrors(val errors: List<ValidationError>)
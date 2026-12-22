package com.example.lab10

import com.example.auth.Role
import com.example.auth.SessionUser
import com.example.models.CreateTaskRequest
import com.example.models.ServiceResult
import com.example.models.ValidationError
import com.example.services.TaskService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
private data class ValidationErrorResponse(val errors: List<ValidationError>)

fun Route.securedTaskRoutes(service: TaskService) {
    route("/api/tasks") {
        get {
            call.respond(withContext(Dispatchers.IO) { service.getAllTasks() })
        }

        get("/completed") {
            call.respond(withContext(Dispatchers.IO) { service.getCompletedTasks() })
        }

        get("/pending") {
            call.respond(withContext(Dispatchers.IO) { service.getPendingTasks() })
        }

        get("/high-priority") {
            call.respond(withContext(Dispatchers.IO) { service.getHighPriorityTasks() })
        }

        get("/{id}") {
            val id = call.taskId() ?: return@get
            call.respondResult(withContext(Dispatchers.IO) { service.getTask(id) })
        }

        post {
            val request = call.receive<CreateTaskRequest>()
            val result = withContext(Dispatchers.IO) { service.createTask(request) }
            call.respondResult(result, HttpStatusCode.Created)
        }

        put("/{id}") {
            val id = call.taskId() ?: return@put
            val request = call.receive<CreateTaskRequest>()
            val result = withContext(Dispatchers.IO) { service.updateTask(id, request) }
            call.respondResult(result)
        }

        patch("/{id}/toggle") {
            val id = call.taskId() ?: return@patch
            call.respondResult(withContext(Dispatchers.IO) { service.toggleTask(id) })
        }

        delete("/{id}") {
            if (call.principal<SessionUser>()?.role != Role.ADMIN) {
                call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Admin access required"))
                return@delete
            }

            val id = call.taskId() ?: return@delete
            val result = withContext(Dispatchers.IO) { service.deleteTask(id) }
            call.respondResult(result, HttpStatusCode.NoContent)
        }
    }
}

private suspend fun ApplicationCall.taskId(): Int? {
    val id = parameters["id"]?.toIntOrNull()
    if (id == null) respond(HttpStatusCode.BadRequest, mapOf("message" to "Invalid ID"))
    return id
}

private suspend inline fun <reified T : Any> ApplicationCall.respondResult(
    result: ServiceResult<T>,
    successStatus: HttpStatusCode = HttpStatusCode.OK
) {
    when (result) {
        is ServiceResult.Success -> {
            if (successStatus == HttpStatusCode.NoContent) {
                respond(successStatus)
            } else {
                respond(successStatus, result.data)
            }
        }
        is ServiceResult.ValidationFailure ->
            respond(HttpStatusCode.BadRequest, ValidationErrorResponse(result.errors))
        is ServiceResult.NotFound ->
            respond(HttpStatusCode.NotFound, mapOf("message" to result.message))
    }
}
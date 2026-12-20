package com.example.routes

import com.example.models.CreateBookRequest
import com.example.models.ServiceResult
import com.example.models.UpdateBookRequest
import com.example.models.ValidationError
import com.example.services.BookService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
private data class ValidationErrorResponse(val errors: List<ValidationError>)

@Serializable
private data class ErrorResponse(val message: String)

fun Route.bookRoutes(service: BookService) {
    route("/api/books") {
        get {
            call.respondResult(service.getAllBooks())
        }

        get("/search") {
            val author = call.request.queryParameters["author"]?.trim()
            if (author.isNullOrEmpty()) {
                call.respond(HttpStatusCode.BadRequest, ErrorResponse("Author query parameter is required"))
                return@get
            }
            call.respondResult(service.searchByAuthor(author))
        }

        get("/{id}") {
            val id = call.bookId() ?: return@get
            call.respondResult(service.getBook(id))
        }

        post {
            val request = call.receive<CreateBookRequest>()
            call.respondResult(service.createBook(request), HttpStatusCode.Created)
        }

        put("/{id}") {
            val id = call.bookId() ?: return@put
            val request = call.receive<UpdateBookRequest>()
            call.respondResult(service.updateBook(id, request))
        }

        delete("/{id}") {
            val id = call.bookId() ?: return@delete
            call.respondResult(service.deleteBook(id), HttpStatusCode.NoContent)
        }
    }
}

private suspend fun ApplicationCall.bookId(): Int? {
    val id = parameters["id"]?.toIntOrNull()
    if (id == null) respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid ID"))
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
            respond(HttpStatusCode.NotFound, ErrorResponse(result.message))
        is ServiceResult.Error ->
            respond(HttpStatusCode.InternalServerError, ErrorResponse(result.message))
    }
}
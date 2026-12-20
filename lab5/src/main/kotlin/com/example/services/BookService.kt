package com.example.services

import com.example.models.Book
import com.example.models.CreateBookRequest
import com.example.models.ServiceResult
import com.example.models.UpdateBookRequest
import com.example.models.ValidationError
import com.example.repositories.BookRepository

class BookService(private val repository: BookRepository) {
    fun getAllBooks(): ServiceResult<List<Book>> =
        ServiceResult.Success(repository.findAll())

    fun getBook(id: Int): ServiceResult<Book> {
        val book = repository.findById(id) ?: return missingBook(id)
        return ServiceResult.Success(book)
    }

    @Synchronized
    fun createBook(request: CreateBookRequest): ServiceResult<Book> {
        val errors = validateBook(request.title, request.author, request.isbn, request.year)
        if (errors.isNotEmpty()) return ServiceResult.ValidationFailure(errors)

        return ServiceResult.Success(repository.create(request))
    }

    @Synchronized
    fun updateBook(id: Int, request: UpdateBookRequest): ServiceResult<Book> {
        val current = repository.findById(id) ?: return missingBook(id)
        val updated = current.copy(
            title = request.title ?: current.title,
            author = request.author ?: current.author,
            isbn = request.isbn ?: current.isbn,
            year = request.year ?: current.year,
            available = request.available ?: current.available
        )

        val errors = validateBook(updated.title, updated.author, updated.isbn, updated.year, id)
        if (errors.isNotEmpty()) return ServiceResult.ValidationFailure(errors)

        val saved = repository.update(updated) ?: return missingBook(id)
        return ServiceResult.Success(saved)
    }

    @Synchronized
    fun deleteBook(id: Int): ServiceResult<Unit> =
        if (repository.delete(id)) ServiceResult.Success(Unit) else missingBook(id)

    fun searchByAuthor(author: String): ServiceResult<List<Book>> =
        ServiceResult.Success(repository.findByAuthor(author))

    private fun missingBook(id: Int) =
        ServiceResult.NotFound("Book with id $id not found")

    private fun validateBook(
        title: String,
        author: String,
        isbn: String,
        year: Int,
        bookId: Int? = null
    ): List<ValidationError> = buildList {
        if (title.isBlank()) add(ValidationError("title", "Title cannot be blank"))
        if (title.length > 200) add(ValidationError("title", "Title cannot exceed 200 characters"))
        if (author.isBlank()) add(ValidationError("author", "Author cannot be blank"))
        if (year !in 1000..2100) add(ValidationError("year", "Year must be between 1000 and 2100"))

        if (isbn.isBlank()) {
            add(ValidationError("isbn", "ISBN cannot be blank"))
        } else {
            val existing = repository.findByIsbn(isbn)
            if (existing != null && existing.id != bookId) {
                add(ValidationError("isbn", "A book with this ISBN already exists"))
            }
        }
    }
}
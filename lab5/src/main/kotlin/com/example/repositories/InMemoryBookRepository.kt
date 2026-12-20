package com.example.repositories

import com.example.models.Book
import com.example.models.CreateBookRequest

class InMemoryBookRepository : BookRepository {
    private val books = mutableListOf(
        Book(1, "The Pragmatic Programmer", "Hunt & Thomas", "978-0135957059", 2019),
        Book(2, "Clean Code", "Robert C. Martin", "978-0132350884", 2008)
    )
    private var nextId = 3

    @Synchronized
    override fun findAll(): List<Book> = books.toList()

    @Synchronized
    override fun findById(id: Int): Book? = books.find { it.id == id }

    @Synchronized
    override fun findByIsbn(isbn: String): Book? = books.find { it.isbn == isbn }

    @Synchronized
    override fun findByAuthor(author: String): List<Book> =
        books.filter { it.author.contains(author, ignoreCase = true) }

    @Synchronized
    override fun create(request: CreateBookRequest): Book {
        val book = Book(
            id = nextId++,
            title = request.title,
            author = request.author,
            isbn = request.isbn,
            year = request.year
        )
        books.add(book)
        return book
    }

    @Synchronized
    override fun update(book: Book): Book? {
        val index = books.indexOfFirst { it.id == book.id }
        if (index == -1) return null

        books[index] = book
        return book
    }

    @Synchronized
    override fun delete(id: Int): Boolean = books.removeIf { it.id == id }
}
package com.example.lab12

import com.example.auth.InMemoryUserRepository
import com.example.auth.JwtAuth
import com.example.repositories.InMemoryTaskRepository
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MonitoringTest {
    @Test
    fun cachesReadsAndReflectsChanges() {
        val repository = InMemoryTaskRepository()
        val task = repository.create("Original", "", 4)
        val cache = CachedTaskRepository(repository)

        assertEquals(task, cache.findById(task.id))
        assertEquals(task, cache.findById(task.id))
        assertEquals(1L, cache.stats().hitCount)
        assertEquals(1L, cache.stats().missCount)

        cache.update(task.id, "Updated", "", 5)
        assertEquals("Updated", cache.findById(task.id)?.title)
        assertTrue(assertNotNull(cache.toggleCompleted(task.id)).completed)
        assertTrue(cache.delete(task.id))
        assertNull(cache.findById(task.id))
    }

    @Test
    fun healthReportsDatabaseOutage() = testApplication {
        application {
            val auth = JwtAuth(
                "unit-tests-only-key-with-32-bytes",
                InMemoryUserRepository(emptyList())
            )
            val cache = CachedTaskRepository(InMemoryTaskRepository())
            monitoredTaskModule(cache, auth, databaseHealthy = { false })
        }

        val response = client.get("/health")
        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertTrue(response.bodyAsText().contains("DOWN"))
    }
}
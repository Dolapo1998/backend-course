package com.example.lab12

import com.example.models.Task
import com.example.repositories.TaskRepository
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import kotlinx.serialization.Serializable
import java.time.Duration

class CachedTaskRepository(private val repository: TaskRepository) : TaskRepository by repository {
    private val cache: Cache<Int, Task> = Caffeine.newBuilder()
        .maximumSize(1_000)
        .expireAfterWrite(Duration.ofMinutes(10))
        .recordStats()
        .build()

    override fun findById(id: Int): Task? = cache.get(id, repository::findById)

    override fun update(id: Int, title: String, description: String, priority: Int): Task? =
        cache.asMap().compute(id) { _, _ -> repository.update(id, title, description, priority) }

    override fun toggleCompleted(id: Int): Task? =
        cache.asMap().compute(id) { _, _ -> repository.toggleCompleted(id) }

    override fun delete(id: Int): Boolean {
        var deleted = false
        cache.asMap().compute(id) { _, _ ->
            deleted = repository.delete(id)
            null
        }
        return deleted
    }

    fun stats(): CacheStats {
        val stats = cache.stats()
        return CacheStats(stats.hitCount(), stats.missCount(), stats.hitRate(), cache.estimatedSize())
    }
}

@Serializable
data class CacheStats(val hitCount: Long, val missCount: Long, val hitRate: Double, val size: Long)
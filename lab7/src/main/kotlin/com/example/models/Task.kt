package com.example.models

import kotlinx.serialization.Serializable

@Serializable
data class Task(
    val id: Int,
    val title: String,
    val description: String,
    val completed: Boolean,
    val priority: Int,
    val createdAt: String
)

@Serializable
data class CreateTaskRequest(
    val title: String,
    val description: String = "",
    val priority: Int = 3
)
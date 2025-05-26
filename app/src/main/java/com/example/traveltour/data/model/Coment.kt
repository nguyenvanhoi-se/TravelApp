package com.example.traveltour.data.model

import java.util.UUID

data class Comment(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val userName: String = "",
    val commentText: String = "",
    val rating: Float = 0f,
    val timestamp: Long = 0L
)

package com.example.traveltour.data.model

import com.google.firebase.database.PropertyName

data class Message(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    val timestamp: Long = 0L,
    @PropertyName("read") val isRead: Boolean = false
)
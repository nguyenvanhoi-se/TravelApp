package com.example.traveltour.data.model

data class Chat(
    val id: String = "",
    val userId: String = "",
    val adminId: String = "",
    val bookingId: String = "",
    val lastMessage: String = "",
    val lastMessageTimestamp: Long = 0L,
    val participants: List<String> = emptyList()
)
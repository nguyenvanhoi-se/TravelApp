package com.example.traveltour.data.model

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "user",
    val avatarUrl: String = "",
    val favorite: List<String> = emptyList(),
    val booking: List<String> = emptyList(),
    val chatIds: List<String> = emptyList()
)

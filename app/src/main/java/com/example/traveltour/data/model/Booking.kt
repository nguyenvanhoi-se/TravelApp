package com.example.traveltour.data.model

data class Booking(
    val id: String = "",
    val userId: String = "",
    val tourId: String = "",
    val bookingDate: Long = System.currentTimeMillis(),
    val numberOfPeople: Int = 1,
    val status: String = "pending",
    val totalPrice: Double = 0.0,
    val chatId: String? = null
)

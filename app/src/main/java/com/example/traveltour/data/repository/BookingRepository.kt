package com.example.traveltour.data.repository

import android.util.Log
import com.example.traveltour.data.model.Booking
import com.example.traveltour.data.source.firebase.FirebaseBookingSource
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class BookingRepository(private val source: FirebaseBookingSource = FirebaseBookingSource()) {

    suspend fun getAllBookings(): List<Booking> {
        return source.getAllBookings()
    }

    suspend fun getBookingsByUserId(userId: String): List<Booking> {
        return source.getBookingsByUserId(userId)
    }

    suspend fun createBooking(booking: Booking): String {
        return source.createBooking(booking)
    }

    suspend fun updateBookingStatus(bookingId: String, newStatus: String) {
        source.updateBookingStatus(bookingId, newStatus)
    }

    suspend fun updateBookingChatId(bookingId: String, chatId: String) {
        try {
            FirebaseFirestore.getInstance().collection("bookings").document(bookingId)
                .update("chatId", chatId).await()
            Log.d("BookingRepository", "Đã cập nhật chatId $chatId cho booking $bookingId")
        } catch (e: Exception) {
            Log.e("BookingRepository", "Lỗi khi cập nhật chatId: ${e.message}", e)
        }
    }
}
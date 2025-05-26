package com.example.traveltour.data.repository

import com.example.traveltour.data.model.Booking
import com.example.traveltour.data.source.firebase.FirebaseBookingSource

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
}
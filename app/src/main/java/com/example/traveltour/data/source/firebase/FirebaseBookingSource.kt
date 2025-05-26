package com.example.traveltour.data.source.firebase

import com.example.traveltour.data.model.Booking
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseBookingSource {
    private val db = FirebaseFirestore.getInstance()
    private val bookingRef = db.collection("bookings")

    suspend fun getAllBookings(): List<Booking> {
        val result = bookingRef.get().await()
        return result.documents.mapNotNull { doc ->
            val booking = doc.toObject(Booking::class.java)
            if (booking != null) {
                Booking(
                    id = doc.id,
                    userId = booking.userId,
                    tourId = booking.tourId,
                    numberOfPeople = booking.numberOfPeople,
                    bookingDate = booking.bookingDate,
                    status = booking.status,
                )
            } else null
        }
    }

    suspend fun getBookingsByUserId(userId: String): List<Booking> {
        val result = bookingRef.whereEqualTo("userId", userId).get().await()
        return result.documents.mapNotNull { doc ->
            val booking = doc.toObject(Booking::class.java)
            if (booking != null) {
                Booking(
                    id = doc.id,
                    userId = booking.userId,
                    tourId = booking.tourId,
                    numberOfPeople = booking.numberOfPeople,
                    bookingDate = booking.bookingDate,
                    status = booking.status,
                )
            } else null
        }
    }

    suspend fun updateBooking(booking: Booking) {
        booking.id.let { id ->
            bookingRef.document(id).set(booking).await()
        }
    }

    suspend fun updateBookingStatus(bookingId: String, newStatus: String) {
        bookingRef.document(bookingId).update("status", newStatus).await()
    }

    suspend fun createBooking(booking: Booking): String {
        val docRef = bookingRef.add(booking).await()
        return docRef.id
    }

    suspend fun deleteBooking(id: String) {
        bookingRef.document(id).delete().await()
    }
}
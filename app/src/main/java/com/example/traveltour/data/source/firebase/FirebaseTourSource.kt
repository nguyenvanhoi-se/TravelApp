package com.example.traveltour.data.source.firebase

import android.util.Log
import com.example.traveltour.data.model.Tour
import com.example.traveltour.data.model.Comment
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirebaseTourSource {
    private val db = FirebaseFirestore.getInstance()
    private val tourRef = db.collection("traveltour")

    suspend fun getAllTours(): List<Tour> {
        return try {
            tourRef.get().await().toObjects(Tour::class.java)
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error getting all tours: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getTourById(id: String): Tour? {
        return try {
            val doc = tourRef.document(id).get().await()
            if (doc.exists()) {
                val tour = doc.toObject(Tour::class.java)?.copy(id = doc.id)
                val comments = tourRef.document(id).collection("comments").get().await()
                    .toObjects(Comment::class.java)
                tour?.copy(comments = comments)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error getting tour $id: ${e.message}", e)
            null
        }
    }

    suspend fun addTour(tour: Tour) {
        try {
            val doc = tourRef.document()
            tourRef.document(doc.id).set(tour.copy(id = doc.id)).await()
            Log.d("FirebaseTourSource", "Tour ${doc.id} added successfully")
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error adding tour: ${e.message}", e)
        }
    }

    suspend fun updateTour(tour: Tour) {
        try {
            tourRef.document(tour.id).set(tour).await()
            Log.d("FirebaseTourSource", "Tour ${tour.id} updated successfully")
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error updating tour: ${e.message}", e)
        }
    }

    suspend fun deleteTour(id: String) {
        try {
            tourRef.document(id).delete().await()
            Log.d("FirebaseTourSource", "Tour $id deleted successfully")
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error deleting tour: ${e.message}", e)
        }
    }

    suspend fun updateRating(tourId: String, newRating: Double) {
        try {
            val tourDocRef = tourRef.document(tourId)
            val snapshot = tourDocRef.get().await()
            if (snapshot.exists()) {
                tourDocRef.update("rating", newRating).await()
                Log.d("FirebaseTourSource", "Rating updated for tour $tourId")
            } else {
                Log.w("FirebaseTourSource", "Tour $tourId does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error updating rating: ${e.message}", e)
        }
    }

    suspend fun updateFavorite(tourId: String, isFavorite: Boolean, numOfFavorites: Int) {
        try {
            val tourDocRef = tourRef.document(tourId)
            val snapshot = tourDocRef.get().await()
            if (snapshot.exists()) {
                tourDocRef.update(
                    mapOf(
                        "isFavorite" to isFavorite,
                        "numOfFavorites" to numOfFavorites
                    )
                ).await()
                Log.d("FirebaseTourSource", "Favorite updated for tour $tourId")
            } else {
                Log.w("FirebaseTourSource", "Tour $tourId does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error updating favorite: ${e.message}", e)
        }
    }

    suspend fun addComment(tourId: String, comment: Comment) {
        try {
            val commentId = comment.id
            val tourDocRef = tourRef.document(tourId)
            val tourSnapshot = tourDocRef.get().await()
            if (tourSnapshot.exists()) {
                tourDocRef.collection("comments").document(commentId)
                    .set(comment).await()
                Log.d("FirebaseTourSource", "Comment $commentId added to tour $tourId")
            } else {
                Log.w("FirebaseTourSource", "Tour $tourId does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseTourSource", "Error adding comment: ${e.message}", e)
        }
    }
}
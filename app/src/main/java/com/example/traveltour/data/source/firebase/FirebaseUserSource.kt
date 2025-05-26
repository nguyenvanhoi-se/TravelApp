package com.example.traveltour.data.source.firebase

import com.example.traveltour.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import android.util.Log
import java.lang.Exception

class FirebaseUserSource {
    private val db = FirebaseFirestore.getInstance()
    private val userRef = db.collection("users")

    suspend fun getUserById(id: String): User? {
        return try {
            val doc = userRef.document(id).get().await()
            if (doc.exists()) doc.toObject(User::class.java) else null
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error getting user: ${e.message}")
            null
        }
    }

    suspend fun createUser(user: User) {
        try {
            val doc = userRef.document(user.id).get().await()
            if (!doc.exists()) {
                userRef.document(user.id).set(user).await()
            } else {
                Log.w("FirebaseUserSource", "User with ID ${user.id} already exists.")
            }
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error creating user: ${e.message}")
        }
    }

    suspend fun updateUser(user: User) {
        try {
            userRef.document(user.id).update(
                "name", user.name,
                "email", user.email,
                "phone", user.phone,
                "role", user.role,
                "avatarUrl", user.avatarUrl
            ).await()
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error updating user: ${e.message}")
        }
    }

    suspend fun getAllUsers(): List<User> {
        return try {
            userRef.get().await().toObjects(User::class.java)
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error getting all users: ${e.message}")
            emptyList()
        }
    }

    suspend fun deleteUser(userId: String) {
        try {
            userRef.document(userId).delete().await()
            Log.d("FirebaseUserSource", "User $userId deleted successfully.")
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error deleting user: ${e.message}")
        }
    }

    suspend fun updateUserRole(userId: String, isAdmin: Boolean) {
        try {
            val role = if (isAdmin) "admin" else "user"
            userRef.document(userId).update("role", role).await()
            Log.d("FirebaseUserSource", "User $userId role updated to $role.")
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error updating user role: ${e.message}")
        }
    }

    suspend fun getBookingData(userId: String): List<String> {
        return try {
            val doc = userRef.document(userId).get().await()
            doc.get("booking") as? List<String> ?: emptyList()
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error getting booking data: ${e.message}")
            emptyList()
        }
    }

    suspend fun saveBookingData(userId: String, tourId: String) {
        try {
            val userDocRef = userRef.document(userId)
            val snapshot = userDocRef.get().await()
            if (snapshot.exists()) {
                val currentBookings = snapshot.get("booking") as? List<String> ?: emptyList()
                val updatedBookings = currentBookings + tourId
                userDocRef.update("booking", updatedBookings).await()
                Log.d("FirebaseUserSource", "Booking data updated for $userId")
            }
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error saving booking data: ${e.message}")
        }
    }

    suspend fun getFavoriteTourIds(userId: String): List<String> {
        return try {
            val doc = userRef.document(userId).get().await()
            doc.get("favorite") as? List<String> ?: emptyList()
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error getting favorite list: ${e.message}")
            emptyList()
        }
    }

    suspend fun saveFavoriteTour(userId: String, tourId: String) {
        try {
            val userDocRef = userRef.document(userId)
            val snapshot = userDocRef.get().await()
            if (snapshot.exists()) {
                val currentFavorites = snapshot.get("favorite") as? List<String> ?: emptyList()
                val updatedFavorites = if (tourId in currentFavorites) {
                    currentFavorites - tourId
                } else {
                    currentFavorites + tourId
                }
                userDocRef.update("favorite", updatedFavorites).await()
                Log.d("FirebaseUserSource", "Favorite list updated for $userId")
            }
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error updating favorite list: ${e.message}")
        }
    }

    suspend fun addChatToUser(userId: String, chatId: String) {
        try {
            val userDocRef = userRef.document(userId)
            val snapshot = userDocRef.get().await()
            if (snapshot.exists()) {
                val currentChatIds = snapshot.get("chatIds") as? List<String> ?: emptyList()
                if (chatId !in currentChatIds) {
                    val updatedChatIds = currentChatIds + chatId
                    userDocRef.update("chatIds", updatedChatIds).await()
                    Log.d("FirebaseUserSource", "Chat $chatId added to user $userId")
                }
            }
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error adding chat to user: ${e.message}")
        }
    }

    suspend fun getChatIds(userId: String): List<String> {
        return try {
            val doc = userRef.document(userId).get().await()
            doc.get("chatIds") as? List<String> ?: emptyList()
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error getting chat IDs: ${e.message}")
            emptyList()
        }
    }

    suspend fun findAdminId(): String? {
        return try {
            val admins = db.collection("users")
                .whereEqualTo("role", "admin")
                .get()
                .await()
                .toObjects(User::class.java)
            Log.d("FirebaseUserSource", "Found ${admins.size} admins with role 'admin'")
            admins.firstOrNull()?.id
        } catch (e: Exception) {
            Log.e("FirebaseUserSource", "Error finding admin: ${e.message}", e)
            null
        }
    }
}
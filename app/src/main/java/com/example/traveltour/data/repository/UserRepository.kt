package com.example.traveltour.data.repository

import com.example.traveltour.data.model.User
import com.example.traveltour.data.source.firebase.FirebaseUserSource

class UserRepository(private val source: FirebaseUserSource = FirebaseUserSource()) {

    suspend fun getUserById(id: String): User? {
        return source.getUserById(id)
    }

    suspend fun createUser(user: User) {
        source.createUser(user)
    }

    suspend fun updateUser(user: User) {
        source.updateUser(user)
    }

    suspend fun deleteUser(userId: String) {
        source.deleteUser(userId)
    }

    suspend fun updateUserRole(userId: String, isAdmin: Boolean) {
        source.updateUserRole(userId, isAdmin)
    }

    suspend fun getAllUsers(): List<User> {
        return source.getAllUsers()
    }

    suspend fun getBookingData(userId: String): List<String> {
        return source.getBookingData(userId)
    }

    suspend fun saveBookingData(userId: String, tourId: String) {
        source.saveBookingData(userId, tourId)
    }

    suspend fun saveFavoriteTour(userId: String, tourId: String) {
        source.saveFavoriteTour(userId, tourId)
    }
    suspend fun getFavoriteTourIds(userId: String): List<String> {
        return source.getFavoriteTourIds(userId)
    }

    suspend fun addChatToUser(userId: String, chatId: String) {
        source.addChatToUser(userId, chatId)
    }

    suspend fun getChatIds(userId: String): List<String> {
        return source.getChatIds(userId)
    }

    suspend fun findAdminId(): String? {
        return source.findAdminId()
    }
}

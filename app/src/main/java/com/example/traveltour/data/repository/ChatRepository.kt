package com.example.traveltour.data.repository

import android.util.Log
import com.example.traveltour.data.model.Booking
import com.example.traveltour.data.model.Chat
import com.example.traveltour.data.source.firebase.FirebaseChatSource
import com.example.traveltour.data.source.firebase.FirebaseUserSource

class ChatRepository(
    private val chatSource: FirebaseChatSource = FirebaseChatSource(),
    private val userSource: FirebaseUserSource = FirebaseUserSource()
) {
    suspend fun createChatForBooking(booking: Booking): String? {
        val adminId = "wqizB19H39N2CQCcrMfPVW2S91r1"
        val userId = booking.userId
        val chatId = booking.id
        val chat = Chat(
            id = chatId,
            userId = userId,
            adminId = adminId,
            bookingId = booking.id,
            participants = listOf(userId, adminId),
            lastMessage = "",
            lastMessageTimestamp = System.currentTimeMillis()
        )
        return try {
            chatSource.createChat(chat)
            userSource.addChatToUser(userId, chatId)
            userSource.addChatToUser(adminId, chatId)
            Log.d("ChatRepository", "Chat $chatId created for booking ${booking.id}")
            chatId
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error creating chat for booking ${booking.id}: ${e.message}", e)
            null
        }
    }

    suspend fun createChatForUserAndAdmin(userId: String, bookingId: String): String? {
        val adminId = "wqizB19H39N2CQCcrMfPVW2S91r1"
        val chatId = bookingId
        val chat = Chat(
            id = chatId,
            userId = userId,
            adminId = adminId,
            bookingId = bookingId,
            participants = listOf(userId, adminId),
            lastMessage = "",
            lastMessageTimestamp = System.currentTimeMillis()
        )
        return try {
            chatSource.createChat(chat)
            userSource.addChatToUser(userId, chatId)
            userSource.addChatToUser(adminId, chatId)
            Log.d("ChatRepository", "Chat $chatId created for user $userId and admin")
            chatId
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error creating chat for user $userId: ${e.message}", e)
            null
        }
    }

    suspend fun getChatById(chatId: String): Chat? {
        return try {
            chatSource.getChatById(chatId)?.also {
                Log.d("ChatRepository", "Retrieved chat $chatId")
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error retrieving chat $chatId: ${e.message}", e)
            null
        }
    }

    suspend fun createChat(chat: Chat) {
        try {
            chatSource.createChat(chat)
            Log.d("ChatRepository", "Chat ${chat.id} created")
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error creating chat: ${e.message}", e)
        }
    }

    suspend fun updateLastMessage(chatId: String, lastMessage: String, timestamp: Long) {
        try {
            chatSource.updateLastMessage(chatId, lastMessage, timestamp)
            Log.d("ChatRepository", "Last message updated for chat $chatId")
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error updating last message for chat $chatId: ${e.message}", e)
        }
    }
}
package com.example.traveltour.data.repository

import android.util.Log
import com.example.traveltour.data.model.Chat
import com.example.traveltour.data.source.firebase.FirebaseChatSource
import java.util.UUID

class ChatRepository(private val source: FirebaseChatSource = FirebaseChatSource()) {

    suspend fun createChat(chat: Chat) {
        source.createChat(chat)
    }

    suspend fun getChatById(chatId: String): Chat? {
        return source.getChatById(chatId)
    }

    suspend fun getChatsByUserId(userId: String): List<Chat> {
        return source.getChatsByUserId(userId)
    }

    suspend fun updateLastMessage(chatId: String, lastMessage: String, timestamp: Long) {
        source.updateLastMessage(chatId, lastMessage, timestamp)
    }

    suspend fun deleteChat(chatId: String) {
        source.deleteChat(chatId)
    }

    suspend fun startChatWithAdmin(userId: String, adminId: String, tourId: String): String? {
        return try {
            val chatId = UUID.randomUUID().toString()
            val chat = Chat(
                id = chatId,
                userId = userId,
                adminId = adminId,
                participants = listOf(userId, adminId),
                lastMessage = "Hỏi về tour $tourId",
                lastMessageTimestamp = System.currentTimeMillis()
            )
            FirebaseChatSource().createChat(chat)
            UserRepository().addChatToUser(userId, chatId)
            UserRepository().addChatToUser(adminId, chatId)
            chatId
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error starting chat: ${e.message}", e)
            null
        }
    }
}
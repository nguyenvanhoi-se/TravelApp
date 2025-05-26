package com.example.traveltour.data.repository

import com.example.traveltour.data.model.Message
import com.example.traveltour.data.source.firebase.FirebaseMessageSource
import java.util.UUID

class MessageRepository(private val source: FirebaseMessageSource = FirebaseMessageSource()) {

    suspend fun sendMessage(message: Message, chatId: String, lastMessage: String) {
        try {
            val messageWithId = message.copy(id = UUID.randomUUID().toString())
            source.sendMessage(messageWithId)
            ChatRepository().updateLastMessage(chatId, lastMessage, System.currentTimeMillis())
        } catch (e: Exception) {
        }
    }

    suspend fun getMessagesByChatId(chatId: String): List<Message> {
        return source.getMessagesByChatId(chatId)
    }

    suspend fun markMessageAsRead(messageId: String, chatId: String) {
        source.markMessageAsRead(messageId, chatId)
    }
}
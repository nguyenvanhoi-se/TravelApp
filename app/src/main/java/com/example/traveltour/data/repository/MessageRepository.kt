package com.example.traveltour.data.repository

import android.util.Log
import com.example.traveltour.data.model.Message
import com.example.traveltour.data.source.firebase.FirebaseMessageSource
import java.util.UUID

class MessageRepository(
    private val messageSource: FirebaseMessageSource = FirebaseMessageSource(),
    private val chatRepository: ChatRepository = ChatRepository()
) {

    suspend fun sendMessage(message: Message, chatId: String, lastMessage: String) {
        try {
            // Ensure the message has a unique ID
            val messageWithId = if (message.id.isBlank()) {
                message.copy(id = UUID.randomUUID().toString(), chatId = chatId)
            } else {
                message
            }
            // Send the message using FirebaseMessageSource
            messageSource.sendMessage(messageWithId)
            // Update the last message in the chat
            chatRepository.updateLastMessage(chatId, lastMessage, System.currentTimeMillis())
            Log.d("MessageRepository", "Message sent successfully: ${messageWithId.id}")
        } catch (e: Exception) {
            Log.e("MessageRepository", "Error sending message: ${e.message}", e)
            throw e
        }
    }

    suspend fun getMessagesByChatId(chatId: String): List<Message> {
        return try {
            messageSource.getMessagesByChatId(chatId).also {
                Log.d("MessageRepository", "Retrieved ${it.size} messages for chat $chatId")
            }
        } catch (e: Exception) {
            Log.e("MessageRepository", "Error retrieving messages for chat $chatId: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun markMessageAsRead(messageId: String, chatId: String) {
        try {
            messageSource.markMessageAsRead(messageId, chatId)
            Log.d("MessageRepository", "Message $messageId marked as read in chat $chatId")
        } catch (e: Exception) {
            Log.e("MessageRepository", "Error marking message as read: ${e.message}", e)
        }
    }
}
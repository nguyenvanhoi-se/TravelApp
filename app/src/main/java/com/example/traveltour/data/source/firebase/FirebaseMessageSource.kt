package com.example.traveltour.data.source.firebase

import com.example.traveltour.data.model.Message
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import android.util.Log

class FirebaseMessageSource {
    private val db = FirebaseFirestore.getInstance()

    suspend fun sendMessage(message: Message) {
        try {
            val chatDocRef = db.collection("chats").document(message.chatId)
            val chatSnapshot = chatDocRef.get().await()
            if (chatSnapshot.exists()) {
                chatDocRef.collection("messages").document(message.id).set(message).await()
                Log.d("FirebaseMessageSource", "Message ${message.id} sent successfully to chat ${message.chatId}")
            } else {
                Log.w("FirebaseMessageSource", "Chat ${message.chatId} does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseMessageSource", "Error sending message ${message.id}: ${e.message}", e)
        }
    }

    suspend fun getMessagesByChatId(chatId: String): List<Message> {
        return try {
            val chatDocRef = db.collection("chats").document(chatId)
            val chatSnapshot = chatDocRef.get().await()
            if (chatSnapshot.exists()) {
                val messages = chatDocRef.collection("messages")
                    .orderBy("timestamp", Query.Direction.ASCENDING)
                    .get().await()
                    .toObjects(Message::class.java)
                Log.d("FirebaseMessageSource", "Retrieved ${messages.size} messages for chat $chatId")
                messages
            } else {
                Log.w("FirebaseMessageSource", "Chat $chatId does not exist")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e("FirebaseMessageSource", "Error getting messages for chat $chatId: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun markMessageAsRead(messageId: String, chatId: String) {
        try {
            val messageRef = db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
            val snapshot = messageRef.get().await()
            if (snapshot.exists()) {
                messageRef.update("isRead", true).await()
                Log.d("FirebaseMessageSource", "Message $messageId marked as read in chat $chatId")
            } else {
                Log.w("FirebaseMessageSource", "Message $messageId in chat $chatId does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseMessageSource", "Error marking message $messageId as read: ${e.message}", e)
        }
    }
}
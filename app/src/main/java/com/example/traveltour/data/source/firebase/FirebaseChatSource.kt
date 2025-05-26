package com.example.traveltour.data.source.firebase

import com.example.traveltour.data.model.Chat
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import android.util.Log

class FirebaseChatSource {
    private val db = FirebaseFirestore.getInstance()
    private val chatRef = db.collection("chats")

    suspend fun createChat(chat: Chat) {
        try {
            val docRef = chatRef.document(chat.id)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                docRef.set(chat).await()
                Log.d("FirebaseChatSource", "Chat ${chat.id} created successfully")
            } else {
                Log.w("FirebaseChatSource", "Chat ${chat.id} already exists")
            }
        } catch (e: Exception) {
            Log.e("FirebaseChatSource", "Error creating chat: ${e.message}", e)
        }
    }

    suspend fun getChatById(chatId: String): Chat? {
        return try {
            val doc = chatRef.document(chatId).get().await()
            if (doc.exists()) {
                doc.toObject(Chat::class.java)
            } else {
                Log.w("FirebaseChatSource", "Chat $chatId does not exist")
                null
            }
        } catch (e: Exception) {
            Log.e("FirebaseChatSource", "Error getting chat $chatId: ${e.message}", e)
            null
        }
    }

    suspend fun getChatsByUserId(userId: String): List<Chat> {
        return try {
            val result = chatRef.whereArrayContains("participants", userId).get().await()
            result.toObjects(Chat::class.java).also {
                Log.d("FirebaseChatSource", "Retrieved ${it.size} chats for user $userId")
            }
        } catch (e: Exception) {
            Log.e("FirebaseChatSource", "Error getting chats for user $userId: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun updateLastMessage(chatId: String, lastMessage: String, timestamp: Long) {
        try {
            val docRef = chatRef.document(chatId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "lastMessage" to lastMessage,
                        "lastMessageTimestamp" to timestamp
                    )
                ).await()
                Log.d("FirebaseChatSource", "Last message updated for chat $chatId")
            } else {
                Log.w("FirebaseChatSource", "Chat $chatId does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseChatSource", "Error updating last message for chat $chatId: ${e.message}", e)
        }
    }

    suspend fun deleteChat(chatId: String) {
        try {
            val docRef = chatRef.document(chatId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.delete().await()
                Log.d("FirebaseChatSource", "Chat $chatId deleted successfully")
            } else {
                Log.w("FirebaseChatSource", "Chat $chatId does not exist")
            }
        } catch (e: Exception) {
            Log.e("FirebaseChatSource", "Error deleting chat $chatId: ${e.message}", e)
        }
    }
}
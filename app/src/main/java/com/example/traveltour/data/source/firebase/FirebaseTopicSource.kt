package com.example.traveltour.data.source.firebase

import com.example.traveltour.data.model.Topic
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseTopicSource {
    private val db = FirebaseFirestore.getInstance()
    private val topicRef = db.collection("topics")

    suspend fun getAllTopics(): List<Topic> {
        return try {
            topicRef.get().await().toObjects(Topic::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getTopicById(id: String): Topic? {
        val doc = topicRef.document(id).get().await()
        return if (doc.exists()) doc.toObject(Topic::class.java)?.copy(id = doc.id) else null
    }

    suspend fun addTopic(topic: Topic) {
        val doc = topicRef.document()
        topicRef.document(doc.id).set(topic.copy(id = doc.id)).await()
    }

    suspend fun updateTopic(topic: Topic) {
        topicRef.document(topic.id).set(topic).await()
    }

    suspend fun deleteTopic(id: String) {
        topicRef.document(id).delete().await()
    }
}
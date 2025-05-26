package com.example.traveltour.data.model

data class Tour(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val imageUrl: String = "",
    val price: Double = 0.0,
    val topicName: String = "",
    val rating: Double = 0.0,
    val numOfFavorites: Int = 0,
    val comments: List<Comment> = emptyList(),
    @Transient val isFavorite: Boolean = false
)

package com.example.traveltour.data.repository

import com.example.traveltour.data.model.Tour
import com.example.traveltour.data.model.Comment
import com.example.traveltour.data.source.firebase.FirebaseTourSource

class TourRepository(private val source: FirebaseTourSource = FirebaseTourSource()) {

    suspend fun getAllTours(): List<Tour> {
        return source.getAllTours()
    }

    suspend fun getTourById(id: String): Tour? {
        return source.getTourById(id)
    }

    suspend fun addTour(tour: Tour) {
        source.addTour(tour)
    }

    suspend fun updateTour(tour: Tour) {
        source.updateTour(tour)
    }

    suspend fun deleteTour(id: String) {
        source.deleteTour(id)
    }

    suspend fun addComment(tourId: String, comment: Comment) {
        source.addComment(tourId, comment)
    }

    suspend fun updateRating(tourId: String, newRating: Double) {
        source.updateRating(tourId, newRating)
    }

    suspend fun updateFavorite(tourId: String, isFavorite: Boolean, numOfFavorites: Int) {
        source.updateFavorite(tourId, isFavorite, numOfFavorites)
    }
}
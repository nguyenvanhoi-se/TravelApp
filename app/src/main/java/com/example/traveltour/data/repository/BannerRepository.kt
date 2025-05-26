package com.example.traveltour.data.repository

import com.example.traveltour.data.model.Banner
import com.example.traveltour.data.source.firebase.FirebaseBannerSource

class BannerRepository(private val source: FirebaseBannerSource = FirebaseBannerSource()) {

    suspend fun getAllBanners(): List<Banner> {
        return source.getAllBanners()
    }

    suspend fun createBanner(banner: Banner) {
        source.createBanner(banner)
    }

    suspend fun updateBanner(banner: Banner) {
        source.updateBanner(banner)
    }

    suspend fun deleteBanner(id: String) {
        source.deleteBanner(id)
    }
}

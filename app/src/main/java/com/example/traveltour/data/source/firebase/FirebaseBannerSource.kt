package com.example.traveltour.data.source.firebase

import android.util.Log
import com.example.traveltour.data.model.Banner
import com.example.traveltour.data.source.cloudinary.CloudinaryImageUploader
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.io.File

class FirebaseBannerSource {

    private val db = FirebaseFirestore.getInstance()
    private val bannerRef = db.collection("banners")

    suspend fun getAllBanners(): List<Banner> {
        return try {
            val snapshot = bannerRef.get().await()
            val banners = snapshot.documents.mapNotNull { doc ->
                try {
                    val banner = doc.toObject(Banner::class.java)?.copy(id = doc.id)
                    banner
                } catch (e: Exception) {
                    Log.e("FirebaseBannerSource", "Lỗi khi ánh xạ banner ${doc.id}: ${e.message}", e)
                    null
                }
            }
            Log.d("FirebaseBannerSource", "Đã lấy được ${banners.size} banner: $banners")
            banners
        } catch (e: Exception) {
            Log.e("FirebaseBannerSource", "Lỗi khi lấy banner từ Firestore: ${e.message}", e)
            throw e // Ném ngoại lệ để BannerViewModel xử lý
        }
    }

    suspend fun createBanner(banner: Banner) {
        try {
            bannerRef.document(banner.id).set(banner).await()
            Log.d("FirebaseBannerSource", "Tạo banner thành công: ${banner.id}")
        } catch (e: Exception) {
            Log.e("FirebaseBannerSource", "Lỗi khi tạo banner: ${e.message}", e)
            throw e
        }
    }

    suspend fun updateBanner(banner: Banner) {
        try {
            bannerRef.document(banner.id).update(
                "imageUrl", banner.imageUrl,
                "title", banner.title
            ).await()
            Log.d("FirebaseBannerSource", "Cập nhật banner thành công: ${banner.id}")
        } catch (e: Exception) {
            Log.e("FirebaseBannerSource", "Lỗi khi cập nhật banner: ${e.message}", e)
            throw e
        }
    }

    suspend fun deleteBanner(id: String) {
        try {
            bannerRef.document(id).delete().await()
            Log.d("FirebaseBannerSource", "Xóa banner thành công: $id")
        } catch (e: Exception) {
            Log.e("FirebaseBannerSource", "Lỗi khi xóa banner: ${e.message}", e)
            throw e
        }
    }

    suspend fun uploadImageToCloudinary(imageFile: File): String? {
        return CloudinaryImageUploader.uploadImage(imageFile)
    }
}
package com.example.traveltour.data.source.cloudinary

import android.util.Log
import com.cloudinary.Cloudinary
import com.cloudinary.utils.ObjectUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import android.content.Context
import android.net.Uri
import java.io.FileOutputStream

object CloudinaryImageUploader {
    private val cloudinary = Cloudinary(
        mapOf(
            "cloud_name" to "dkbfjonwu",
            "api_key" to "661912775366688",
            "api_secret" to "o3GJSZu88fC2IJxYMkS1p9AKQZI"
        )
    )

    /**
     * Upload ảnh lên Cloudinary và trả về URL ảnh
     * @param imageFile File ảnh muốn upload
     * @return secure_url (link ảnh sau khi upload)
     */
    suspend fun uploadImage(imageFile: File): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val result = cloudinary.uploader().upload(imageFile, ObjectUtils.emptyMap())
            result["secure_url"] as? String
        } catch (e: Exception) {
            Log.e("CloudinaryUpload", "Upload failed: ${e.message}")
            null
        }
    }
    fun uriToFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val file = File(context.cacheDir, "temp_image_${System.currentTimeMillis()}.jpg")
            inputStream?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file
        } catch (e: Exception) {
            Log.e("UriToFile", "Failed to convert Uri to File: ${e.message}")
            null
        }
    }
}

package com.flashcam.app.data.ai

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.flashcam.app.BuildConfig
import com.flashcam.app.data.gallery.MediaStorePhotoSaver
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Enhances a locally processed photo through the user's configured HTTPS backend.
 * The original local photo is never deleted; the enhanced result is saved separately.
 */
class EnhancementWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val uriText = inputData.getString(KEY_IMAGE_URI) ?: return Result.failure()
        val imageUri = Uri.parse(uriText)
        val consent = inputData.getBoolean(KEY_CLOUD_CONSENT, false)
        val baseUrl = BuildConfig.AI_API_BASE_URL
        if (!consent || baseUrl.isBlank()) {
            return Result.success(androidx.work.workDataOf(
                KEY_STATUS to if (!consent) "LOCAL_ONLY_NO_UPLOAD_CONSENT" else "LOCAL_ONLY_BACKEND_NOT_CONFIGURED"
            ))
        }

        return try {
            require(baseUrl.startsWith("https://")) { "AI backend must use HTTPS" }
            require(baseUrl.endsWith("/")) { "AI_API_BASE_URL must end with /" }
            val imageBytes = applicationContext.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return Result.retry()
            val api = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okhttp3.OkHttpClient.Builder()
                    .callTimeout(90, TimeUnit.SECONDS)
                    .build())
                .build()
                .create(FlashCamAiApi::class.java)
            val mediaType = "image/jpeg".toMediaType()
            val imagePart = MultipartBody.Part.createFormData(
                "image", "flashcam.jpg", imageBytes.toRequestBody(mediaType)
            )
            val preset = inputData.getString(KEY_PRESET).orEmpty()
                .toRequestBody("text/plain".toMediaType())
            val lighting = inputData.getString(KEY_LIGHTING).orEmpty()
                .toRequestBody("text/plain".toMediaType())
            val response = api.enhance(imagePart, preset, lighting)
            if (!response.isSuccessful) return if (response.code() in 500..599) Result.retry() else Result.failure()
            val enhancedBytes = response.body()?.bytes() ?: return Result.retry()
            val enhancedBitmap = BitmapFactory.decodeByteArray(enhancedBytes, 0, enhancedBytes.size)
                ?: return Result.failure()
            val savedUri = MediaStorePhotoSaver.save(
                applicationContext,
                enhancedBitmap,
                "FlashCam_AI_${System.currentTimeMillis()}.jpg"
            )
            enhancedBitmap.recycle()
            Result.success(androidx.work.workDataOf(
                KEY_STATUS to "AI_ENHANCED",
                KEY_ENHANCED_URI to savedUri.toString()
            ))
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_IMAGE_URI = "image_uri"
        const val KEY_PRESET = "preset"
        const val KEY_LIGHTING = "lighting"
        const val KEY_CLOUD_CONSENT = "cloud_consent"
        const val KEY_STATUS = "enhancement_status"
        const val KEY_ENHANCED_URI = "enhanced_uri"
    }
}

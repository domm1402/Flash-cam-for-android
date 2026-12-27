package com.flashcam.app.data.ai

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.flashcam.app.data.gallery.MediaStorePhotoSaver
import java.io.File
import java.io.FileOutputStream

/**
 * Durable queue entry point. Until a private backend URL is configured, the already
 * processed local photo remains the saved result; no provider key is bundled in the app.
 * Step 4's backend wiring can replace the explicit local-only branch below.
 */
class EnhancementWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val uriText = inputData.getString(KEY_IMAGE_URI) ?: return Result.failure()
        val imageUri = Uri.parse(uriText)
        return try {
            // The API contract is defined in FlashCamAiApi. Backend configuration and
            // upload-consent UX are required before any image is sent off-device.
            val hasBackend = !BuildConfigAccess.aiBaseUrl(applicationContext).isNullOrBlank()
            if (!hasBackend) {
                return Result.success(androidx.work.workDataOf(KEY_STATUS to "LOCAL_ONLY_BACKEND_NOT_CONFIGURED"))
            }
            // Do not silently upload photos. A consented, authenticated backend client
            // will be connected in the next integration pass.
            Result.success(androidx.work.workDataOf(KEY_STATUS to "WAITING_FOR_CONSENTED_BACKEND_CLIENT"))
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_IMAGE_URI = "image_uri"
        const val KEY_STATUS = "enhancement_status"
    }
}

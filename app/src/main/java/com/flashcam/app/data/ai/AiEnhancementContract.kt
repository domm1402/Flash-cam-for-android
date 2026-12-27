package com.flashcam.app.data.ai

/**
 * Contract for the authenticated FlashCam enhancement backend.
 * Provider credentials must never be embedded in the Android application.
 */
interface AiEnhancementContract {
    suspend fun enhance(
        imageBytes: ByteArray,
        presetId: String,
        lightingMode: String
    ): ByteArray
}

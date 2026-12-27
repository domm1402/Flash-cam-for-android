package com.flashcam.app.data.ai

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * Implement this endpoint on your own HTTPS backend.
 * Never place an image-provider API key in the Android application.
 * The backend should return the enhanced JPEG bytes in the response body.
 */
interface FlashCamAiApi {
    @Multipart
    @POST("v1/photos/enhance")
    suspend fun enhance(
        @Part image: MultipartBody.Part,
        @Part("preset") preset: okhttp3.RequestBody,
        @Part("lighting") lighting: okhttp3.RequestBody
    ): Response<ResponseBody>
}

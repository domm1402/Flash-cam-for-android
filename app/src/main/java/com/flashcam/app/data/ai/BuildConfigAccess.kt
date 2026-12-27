package com.flashcam.app.data.ai

import android.content.Context

object BuildConfigAccess {
    fun aiBaseUrl(context: Context): String? {
        return try {
            val field = Class.forName(context.packageName + ".BuildConfig").getField("AI_API_BASE_URL")
            field.get(null) as? String
        } catch (_: Exception) {
            null
        }
    }
}

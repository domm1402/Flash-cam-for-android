package com.flashcam.app.data.presets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Typeface
import com.flashcam.app.domain.model.CameraPreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CameraImageProcessor {
    fun process(source: Bitmap, preset: CameraPreset, addDateStamp: Boolean): Bitmap {
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val matrix = when (preset) {
            CameraPreset.CLASSIC_DIGI -> ColorMatrix().apply { setSaturation(0.88f); postConcat(ColorMatrix(floatArrayOf(
                1.08f,0f,0f,0f,8f, 0f,1.04f,0f,0f,5f, 0f,0f,0.96f,0f,0f, 0f,0f,0f,1f,0f
            ))) }
            CameraPreset.Y2K_NIGHT -> ColorMatrix().apply { setSaturation(1.18f); postConcat(ColorMatrix(floatArrayOf(
                1.12f,0f,0f,0f,7f, 0f,0.98f,0f,0f,0f, 0f,0f,1.12f,0f,10f, 0f,0f,0f,1f,0f
            ))) }
            CameraPreset.WARM_FILM -> ColorMatrix(floatArrayOf(
                1.12f,0f,0f,0f,12f, 0f,1.02f,0f,0f,5f, 0f,0f,0.88f,0f,-4f, 0f,0f,0f,1f,0f
            ))
            CameraPreset.COOL_RETRO -> ColorMatrix(floatArrayOf(
                0.94f,0f,0f,0f,0f, 0f,1.02f,0f,0f,3f, 0f,0f,1.12f,0f,9f, 0f,0f,0f,1f,0f
            ))
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(source, 0f, 0f, paint)

        if (addDateStamp) {
            val stamp = SimpleDateFormat("dd MM ''yy", Locale.US).format(Date())
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(255, 151, 82)
                textSize = (output.width * 0.045f).coerceAtLeast(22f)
                typeface = Typeface.create("monospace", Typeface.BOLD)
                setShadowLayer(3f, 1f, 1f, android.graphics.Color.BLACK)
            }
            val x = output.width * 0.045f
            val y = output.height - output.height * 0.055f
            canvas.drawText(stamp, x, y, textPaint)
        }
        return output
    }
}

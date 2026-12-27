package com.flashcam.app.ui.gallery

import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.flashcam.app.data.ai.EnhancementWorker
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class GalleryPhoto(val uri: Uri, val name: String, val dateAdded: Long)

@Composable
fun GalleryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var photos by remember { mutableStateOf<List<GalleryPhoto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var jobs by remember { mutableStateOf<List<WorkInfo>>(emptyList()) }

    LaunchedEffect(Unit) {
        photos = withContext(Dispatchers.IO) { loadFlashCamPhotos(context) }
        loading = false
        WorkManager.getInstance(context).getWorkInfosByTagFlow("flashcam-ai").collect { jobs = it }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF090A0C)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("YOUR ROLL", color = Color(0xFFF4F0E7), fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("${photos.size} FLASHCAM PHOTOS", color = Color(0xFF92969D), fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                Text("BACK", Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onBack).background(Color(0xFF22252A)).padding(horizontal = 14.dp, vertical = 9.dp), color = Color(0xFFFF6A3D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            if (jobs.isNotEmpty()) {
                Surface(color = Color(0xFF17191D), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("AI ENHANCEMENT QUEUE", color = Color(0xFFB9D5C5), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        jobs.take(3).forEach { job ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                val label = job.outputData.getString(EnhancementWorker.KEY_STATUS) ?: job.state.name
                                Text(label.replace('_', ' '), color = Color(0xFFF4F0E7), fontSize = 9.sp)
                                if (job.state == WorkInfo.State.FAILED) {
                                    Text("RETRY", Modifier.clickable { retryEnhancement(context, job) }.padding(5.dp), color = Color(0xFFFF6A3D), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFFFF6A3D)) }
                photos.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("NO SHOTS YET", color = Color(0xFFF4F0E7), fontWeight = FontWeight.Bold)
                        Text("Your saved FlashCam photos will appear here.", color = Color(0xFF92969D), fontSize = 12.sp)
                    }
                }
                else -> LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(photos, key = { it.uri.toString() }) { photo ->
                        Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF17191D)).clickable {
                            val view = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(photo.uri, "image/jpeg")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(view)
                        }) {
                            AsyncImage(model = photo.uri, contentDescription = photo.name, modifier = Modifier.fillMaxWidth().aspectRatio(0.78f))
                            Text(photo.name.removeSuffix(".jpg"), Modifier.padding(8.dp), color = Color(0xFFF4F0E7), fontSize = 9.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun loadFlashCamPhotos(context: android.content.Context): List<GalleryPhoto> {
    val photos = mutableListOf<GalleryPhoto>()
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATE_ADDED
    )
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
    context.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        projection,
        "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
        arrayOf("FlashCam_%"),
        sortOrder
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
        val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
            photos += GalleryPhoto(uri, cursor.getString(nameColumn) ?: "FlashCam.jpg", cursor.getLong(dateColumn))
        }
    }
    return photos
}


private fun retryEnhancement(context: android.content.Context, failed: WorkInfo) {
    val builder = OneTimeWorkRequestBuilder<EnhancementWorker>()
        .addTag("flashcam-ai")
        .setInputData(failed.inputData)
    if (failed.inputData.getBoolean(EnhancementWorker.KEY_CLOUD_CONSENT, false)) {
        builder.setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
    }
    WorkManager.getInstance(context).enqueue(builder.build())
}

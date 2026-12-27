package com.flashcam.app.ui.camera

import android.Manifest
import android.content.Context
import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.flashcam.app.data.ai.EnhancementWorker
import com.flashcam.app.data.gallery.MediaStorePhotoSaver
import com.flashcam.app.data.presets.CameraImageProcessor
import com.flashcam.app.ui.gallery.GalleryActivity
import com.flashcam.app.domain.model.CameraPreset
import com.flashcam.app.domain.model.FlashMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

private val Ink = Color(0xFF090A0C)
private val Panel = Color(0xFF17191D)
private val Raised = Color(0xFF22252A)
private val Cream = Color(0xFFF4F0E7)
private val Muted = Color(0xFF92969D)
private val Signal = Color(0xFFFF6A3D)
private val Mint = Color(0xFFB9D5C5)

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(executor) {
        onDispose { executor.shutdown() }
    }
    val preferences = remember { context.getSharedPreferences("flashcam_preferences", Context.MODE_PRIVATE) }
    var permissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    }
    var preset by remember { mutableStateOf(runCatching { CameraPreset.valueOf(preferences.getString("preset", CameraPreset.CLASSIC_DIGI.name) ?: CameraPreset.CLASSIC_DIGI.name) }.getOrDefault(CameraPreset.CLASSIC_DIGI)) }
    var flash by remember { mutableStateOf(runCatching { FlashMode.valueOf(preferences.getString("flash", FlashMode.AUTO.name) ?: FlashMode.AUTO.name) }.getOrDefault(FlashMode.AUTO)) }
    var front by remember { mutableStateOf(preferences.getBoolean("front_camera", false)) }
    var stamp by remember { mutableStateOf(preferences.getBoolean("date_stamp", true)) }
    var zoom by remember { mutableFloatStateOf(preferences.getFloat("zoom", 1f)) }
    var status by remember { mutableStateOf("READY · LOCAL LOOK + AI QUEUE") }
    var shotCount by remember { mutableIntStateOf(0) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cloudConsent by remember { mutableStateOf(preferences.getBoolean("cloud_ai_consent", false)) }
    var consentAsked by remember { mutableStateOf(preferences.getBoolean("cloud_ai_consent_asked", false)) }
    var pendingEnhancementUri by remember { mutableStateOf<Uri?>(null) }
    var showConsentDialog by remember { mutableStateOf(false) }

    LaunchedEffect(preset, flash, front, stamp, zoom) {
        preferences.edit()
            .putString("preset", preset.name)
            .putString("flash", flash.name)
            .putBoolean("front_camera", front)
            .putBoolean("date_stamp", stamp)
            .putFloat("zoom", zoom)
            .apply()
    }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        status = if (granted) "CAMERA READY" else "CAMERA PERMISSION REQUIRED"
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            importPhoto(context, uri, preset, stamp, executor) { savedUri, result ->
                if (savedUri == null) {
                    status = result
                } else {
                    shotCount += 1
                    status = "IMPORT SAVED · LOCAL LOOK APPLIED"
                    handleEnhancementRequest(context, savedUri, preset, cloudConsent, consentAsked, {
                    pendingEnhancementUri = savedUri
                    showConsentDialog = true
                    }) { queued -> status = queued }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(permissionGranted, front) {
        if (!permissionGranted) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                provider.unbindAll()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
                status = if (front) "FRONT CAMERA READY" else "REAR CAMERA READY"
            } catch (error: Exception) {
                status = "CAMERA ERROR · ${error.localizedMessage ?: "UNAVAILABLE"}"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(zoom, camera) {
        val state = camera?.cameraInfo?.zoomState?.value
        val maxZoom = state?.maxZoomRatio ?: 4f
        camera?.cameraControl?.setZoomRatio(zoom.coerceIn(1f, maxZoom))
    }
    LaunchedEffect(flash, imageCapture) {
        imageCapture?.flashMode = when (flash) {
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
            FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
        }
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("FLASHCAM", color = Cream, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("POCKET DIGITAL CAMERA", color = Muted, fontSize = 8.sp, letterSpacing = 2.sp)
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF203129), border = BorderStroke(1.dp, Color(0xFF3B6952))) {
                        Text(if (cloudConsent) "AI AUTO" else "AI READY", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }

                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Color(0xFF15191B))) {
                    if (permissionGranted) {
                        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                        val previewTint = when (preset) {
                            CameraPreset.CLASSIC_DIGI -> Color(0xFFB8C9A8)
                            CameraPreset.Y2K_NIGHT -> Color(0xFF8797D0)
                            CameraPreset.WARM_FILM -> Color(0xFFFFB66E)
                            CameraPreset.COOL_RETRO -> Color(0xFF79B4D8)
                        }
                        Box(Modifier.fillMaxSize().background(previewTint.copy(alpha = 0.10f)))
                        Column(Modifier.align(Alignment.TopStart).padding(14.dp)) {
                            Text("● LIVE", color = Signal, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(if (front) "FRONT LENS" else "REAR LENS", color = Cream, fontSize = 8.sp, letterSpacing = 1.5.sp)
                        }
                        Column(Modifier.align(Alignment.BottomStart).padding(15.dp)) {
                            if (stamp) Text(SimpleDateFormat("dd MM ''yy", Locale.US).format(Date()), color = Color(0xFFFF995A), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(preset.displayName.uppercase(), color = Cream, fontSize = 9.sp, letterSpacing = 1.5.sp)
                        }
                    } else {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CAMERA ACCESS NEEDED", color = Cream, fontWeight = FontWeight.Bold)
                            Text("Allow camera permission to start the viewfinder.", color = Muted, fontSize = 12.sp)
                            Text("GRANT ACCESS", Modifier.clickable { permissionLauncher.launch(Manifest.permission.CAMERA) }.padding(12.dp), color = Signal, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text("CAMERA PROFILE", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CameraPreset.entries.forEach { item ->
                        val label = when (item) {
                            CameraPreset.CLASSIC_DIGI -> "DIGI"
                            CameraPreset.Y2K_NIGHT -> "Y2K"
                            CameraPreset.WARM_FILM -> "FILM"
                            CameraPreset.COOL_RETRO -> "COOL"
                        }
                        Surface(Modifier.weight(1f).clickable { preset = item }, shape = RoundedCornerShape(9.dp), color = if (preset == item) Signal else Panel, border = if (preset == item) null else BorderStroke(1.dp, Raised)) {
                            Text(label, Modifier.padding(vertical = 10.dp), color = if (preset == item) Ink else Cream, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ZOOM", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                    Slider(zoom, { zoom = it }, valueRange = 1f..4f, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    Text(String.format(Locale.US, "%.1fx", zoom), color = Cream, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Setting("FLASH", flash.name) {
                        flash = when (flash) { FlashMode.AUTO -> FlashMode.ON; FlashMode.ON -> FlashMode.OFF; FlashMode.OFF -> FlashMode.AUTO }
                    }
                    Setting("DATE", if (stamp) "ON" else "OFF") { stamp = !stamp }
                    Setting("CAMERA", if (front) "FRONT" else "REAR") { front = !front }
                    Setting("AI", if (cloudConsent) "ON" else "OFF") {
                        if (cloudConsent) {
                            cloudConsent = false
                            preferences.edit().putBoolean("cloud_ai_consent", false).apply()
                            WorkManager.getInstance(context).cancelAllWorkByTag("flashcam-ai")
                        } else {
                            consentAsked = false
                            preferences.edit().putBoolean("cloud_ai_consent_asked", false).apply()
                            showConsentDialog = true
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(76.dp).clickable { galleryLauncher.launch(ActivityResultContracts.PickVisualMedia.ImageOnly) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(Modifier.size(46.dp), shape = RoundedCornerShape(12.dp), color = Raised) { Box(contentAlignment = Alignment.Center) { Text("▧", color = Cream, fontSize = 22.sp) } }
                        Text("IMPORT", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(Modifier.size(70.dp).clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val capture = imageCapture
                            if (capture == null) {
                                status = "CAMERA NOT READY"
                            } else {
                                val selectedPreset = preset
                                val addDateStamp = stamp
                                status = "CAPTURING…"
                                val temp = File(context.cacheDir, "flashcam_${System.currentTimeMillis()}.jpg")
                                val options = ImageCapture.OutputFileOptions.Builder(temp).build()
                                capture.takePicture(options, executor, object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                        try {
                                            val original = BitmapFactory.decodeFile(temp.absolutePath) ?: error("Unable to decode captured image")
                                            MediaStorePhotoSaver.save(context, original, "FlashCam_ORIGINAL_${System.currentTimeMillis()}.jpg")
                                            val processed = CameraImageProcessor.process(original, selectedPreset, addDateStamp)
                                            val savedUri = MediaStorePhotoSaver.save(context, processed, "FlashCam_${System.currentTimeMillis()}.jpg")
                                            original.recycle()
                                            processed.recycle()
                                            temp.delete()
                                            ContextCompat.getMainExecutor(context).execute {
                                                shotCount += 1
                                                status = "SAVED · RETRO LOOK APPLIED"
                                                handleEnhancementRequest(context, savedUri, selectedPreset, cloudConsent, consentAsked, {
                                                    pendingEnhancementUri = savedUri
                                                    showConsentDialog = true
                                                }) { queued -> status = queued }
                                            }
                                        } catch (error: Exception) {
                                            ContextCompat.getMainExecutor(context).execute {
                                                status = "SAVE FAILED · ${error.localizedMessage ?: "TRY AGAIN"}"
                                            }
                                        }
                                    }
                                    override fun onError(exception: ImageCaptureException) {
                                        ContextCompat.getMainExecutor(context).execute { status = "CAPTURE FAILED · ${exception.message}" }
                                    }
                                })
                            }
                        }, shape = CircleShape, color = Cream, border = BorderStroke(5.dp, Signal)) {
                            Box(contentAlignment = Alignment.Center) { Surface(Modifier.size(48.dp), shape = CircleShape, color = Cream, border = BorderStroke(1.dp, Ink)) {} }
                        }
                        Text("SHUTTER", color = Cream, fontSize = 8.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.width(76.dp).clickable(role = Role.Button) { context.startActivity(Intent(context, GalleryActivity::class.java)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(Modifier.size(46.dp), shape = RoundedCornerShape(12.dp), color = Raised) { Box(contentAlignment = Alignment.Center) { Text(shotCount.toString().padStart(2, '0'), color = Mint, fontFamily = FontFamily.Monospace, fontSize = 17.sp) } }
                        Text("SAVED", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
                    }
                }
                Text(status, Modifier.fillMaxWidth(), color = Mint, fontFamily = FontFamily.Monospace, fontSize = 8.sp, textAlign = TextAlign.Center, maxLines = 2)

                if (showConsentDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            showConsentDialog = false
                            consentAsked = true
                            preferences.edit().putBoolean("cloud_ai_consent_asked", true).apply()
                            pendingEnhancementUri?.let { enqueueEnhancement(context, it, preset, false) }
                            pendingEnhancementUri = null
                        },
                        title = { Text("Enable cloud AI enhancement?") },
                        text = { Text("To enhance every photo with AI, FlashCam must upload a copy to your configured secure HTTPS enhancement server. Your original and local retro edit stay saved on this device. You can decline and keep local-only processing.") },
                        confirmButton = {
                            TextButton(onClick = {
                                cloudConsent = true
                                consentAsked = true
                                preferences.edit().putBoolean("cloud_ai_consent", true).putBoolean("cloud_ai_consent_asked", true).apply()
                                pendingEnhancementUri?.let { enqueueEnhancement(context, it, preset, true) }
                                pendingEnhancementUri = null
                                showConsentDialog = false
                                status = "AI ENHANCEMENT QUEUED"
                            }) { Text("ALLOW AI UPLOAD") }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                cloudConsent = false
                                consentAsked = true
                                preferences.edit().putBoolean("cloud_ai_consent", false).putBoolean("cloud_ai_consent_asked", true).apply()
                                pendingEnhancementUri?.let { enqueueEnhancement(context, it, preset, false) }
                                pendingEnhancementUri = null
                                showConsentDialog = false
                                status = "LOCAL-ONLY MODE ENABLED"
                            }) { Text("KEEP LOCAL ONLY") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Setting(title: String, value: String, onClick: () -> Unit) {
    Surface(Modifier.clickable(onClick = onClick), shape = RoundedCornerShape(9.dp), color = Panel, border = BorderStroke(1.dp, Raised)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
            Text(value, color = Cream, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}

private fun handleEnhancementRequest(
    context: Context,
    uri: Uri,
    selectedPreset: CameraPreset,
    consent: Boolean,
    consentAsked: Boolean,
    requestConsent: () -> Unit,
    onQueued: (String) -> Unit
) {
    if (!consentAsked) requestConsent()
    else {
        enqueueEnhancement(context, uri, selectedPreset, consent)
        onQueued(if (consent) "AI ENHANCEMENT QUEUED" else "LOCAL-ONLY PHOTO SAVED")
    }
}

private fun enqueueEnhancement(context: Context, uri: Uri, preset: CameraPreset, consent: Boolean) {
    // The worker reads the saved MediaStore URI; the local edit remains available if cloud
    // processing is declined or the server is not configured.
    val builder = OneTimeWorkRequestBuilder<EnhancementWorker>()
        .addTag("flashcam-ai")
        .setInputData(Data.Builder()
            .putString(EnhancementWorker.KEY_IMAGE_URI, uri.toString())
            .putString(EnhancementWorker.KEY_PRESET, preset.name)
            .putString(EnhancementWorker.KEY_LIGHTING, "AUTO")
            .putBoolean(EnhancementWorker.KEY_CLOUD_CONSENT, consent)
            .build())
    if (consent) {
        builder.setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
    }
    WorkManager.getInstance(context).enqueue(builder.build())
}

private fun importPhoto(
    context: Context,
    uri: Uri,
    preset: CameraPreset,
    stamp: Boolean,
    executor: java.util.concurrent.Executor,
    onResult: (Uri?, String) -> Unit
) {
    executor.execute {
        try {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: error("Unable to open selected image")
            val processed = CameraImageProcessor.process(bitmap, preset, stamp)
            val saved = MediaStorePhotoSaver.save(context, processed, "FlashCam_Import_${System.currentTimeMillis()}.jpg")
            bitmap.recycle()
            processed.recycle()
            ContextCompat.getMainExecutor(context).execute { onResult(saved, "IMPORT SAVED") }
        } catch (error: Exception) {
            ContextCompat.getMainExecutor(context).execute { onResult(null, "IMPORT FAILED · ${error.localizedMessage ?: "TRY AGAIN"}") }
        }
    }
}

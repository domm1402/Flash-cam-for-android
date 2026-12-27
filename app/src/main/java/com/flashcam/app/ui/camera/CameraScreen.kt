package com.flashcam.app.ui.camera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashcam.app.domain.model.CameraPreset
import com.flashcam.app.domain.model.FlashMode
import java.util.Locale

private val Ink = Color(0xFF090A0C)
private val Panel = Color(0xFF17191D)
private val PanelRaised = Color(0xFF22252A)
private val Cream = Color(0xFFF4F0E7)
private val Muted = Color(0xFF92969D)
private val Signal = Color(0xFFFF6A3D)
private val Mint = Color(0xFFB9D5C5)

@Composable
fun CameraScreen() {
    var preset by remember { mutableStateOf(CameraPreset.CLASSIC_DIGI) }
    var flash by remember { mutableStateOf(FlashMode.AUTO) }
    var front by remember { mutableStateOf(false) }
    var stamp by remember { mutableStateOf(true) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var shots by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("READY · AI ENHANCEMENT ON") }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("FLASHCAM", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("POCKET DIGITAL CAMERA", color = Muted, fontSize = 8.sp, letterSpacing = 2.2.sp)
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF203129), border = BorderStroke(1.dp, Color(0xFF3B6952))) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(Mint))
                            Spacer(Modifier.width(6.dp))
                            Text("AI AUTO", color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                }

                val tint = when (preset) {
                    CameraPreset.CLASSIC_DIGI -> Color(0xFF526B61)
                    CameraPreset.Y2K_NIGHT -> Color(0xFF4B526E)
                    CameraPreset.WARM_FILM -> Color(0xFF92704F)
                    CameraPreset.COOL_RETRO -> Color(0xFF526F86)
                }
                Box(Modifier.fillMaxWidth().aspectRatio(0.91f).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(tint, Color(0xFF1D2224), Color(0xFF101315))))) {
                    // Placeholder artwork. CameraX's live PreviewView is added in Step 3.
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(tint.copy(alpha = 0.42f), Color.Transparent, Color(0xFF080A0B)))))
                    Column(Modifier.align(Alignment.TopStart).padding(15.dp)) {
                        Text("● REC", color = Signal, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        Text(if (front) "FRONT LENS" else "REAR LENS", color = Cream.copy(alpha = 0.8f), fontSize = 8.sp, letterSpacing = 1.5.sp)
                    }
                    Text("FLASHCAM", Modifier.align(Alignment.Center), color = Cream.copy(alpha = 0.16f), fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
                    Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        if (stamp) Text("04 12 '26", color = Color(0xFFFF9A58), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("${preset.displayName.uppercase()} · ${String.format(Locale.US, "%.1f", zoom)}X", color = Cream.copy(alpha = 0.8f), fontSize = 8.sp, letterSpacing = 1.5.sp)
                    }
                    Text("●", Modifier.align(Alignment.TopEnd).padding(16.dp), color = if (front) Muted else Signal, fontSize = 10.sp)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CAMERA PROFILE", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("01 / 04", color = Signal, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CameraPreset.entries.forEach { item ->
                        val label = when (item) {
                            CameraPreset.CLASSIC_DIGI -> "DIGI"
                            CameraPreset.Y2K_NIGHT -> "Y2K"
                            CameraPreset.WARM_FILM -> "FILM"
                            CameraPreset.COOL_RETRO -> "COOL"
                        }
                        Surface(Modifier.weight(1f).clickable { preset = item }, shape = RoundedCornerShape(10.dp), color = if (preset == item) Signal else Panel, border = if (preset == item) null else BorderStroke(1.dp, PanelRaised)) {
                            Text(label, Modifier.padding(vertical = 12.dp, horizontal = 3.dp), color = if (preset == item) Ink else Cream, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, letterSpacing = 1.sp)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ZOOM", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Slider(zoom, { zoom = it }, valueRange = 1f..4f, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    Text(String.format(Locale.US, "%.1fx", zoom), color = Cream, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Setting("FLASH", flash.name, flash != FlashMode.OFF) {
                        flash = when (flash) { FlashMode.AUTO -> FlashMode.ON; FlashMode.ON -> FlashMode.OFF; FlashMode.OFF -> FlashMode.AUTO }
                    }
                    Setting("DATE", if (stamp) "ON" else "OFF", stamp) { stamp = !stamp }
                    Setting("CAMERA", if (front) "FRONT" else "REAR", false) { front = !front }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(74.dp).clickable { status = "GALLERY IMPORT · COMING IN STEP 4" }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(Modifier.size(48.dp), shape = CircleShape, color = PanelRaised) {
                            Box(contentAlignment = Alignment.Center) { Text("▧", color = Cream, fontSize = 22.sp) }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text("GALLERY", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(Modifier.size(76.dp).clickable { shots++; status = "SHOT $shots · QUEUED FOR AI ENHANCEMENT" }, shape = CircleShape, color = Cream, border = BorderStroke(5.dp, Signal)) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(Modifier.size(54.dp), shape = CircleShape, color = Cream, border = BorderStroke(1.dp, Ink)) {}
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text("SHUTTER", color = Cream, fontSize = 9.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.width(74.dp).clickable { status = "LAST SHOTS · COMING IN STEP 3" }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(Modifier.size(48.dp), shape = RoundedCornerShape(12.dp), color = PanelRaised) {
                            Box(contentAlignment = Alignment.Center) { Text(shots.toString().padStart(2, '0'), color = Mint, fontFamily = FontFamily.Monospace, fontSize = 17.sp) }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text("ROLL", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                }
                Text(status, Modifier.fillMaxWidth(), color = Mint, fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Setting(title: String, value: String, active: Boolean, onClick: () -> Unit) {
    Surface(Modifier.clickable(onClick = onClick), shape = RoundedCornerShape(10.dp), color = Panel, border = BorderStroke(1.dp, if (active) Signal.copy(alpha = 0.65f) else PanelRaised)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Muted, fontSize = 8.sp, letterSpacing = 1.3.sp)
            Text(value, color = if (active) Signal else Cream, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}

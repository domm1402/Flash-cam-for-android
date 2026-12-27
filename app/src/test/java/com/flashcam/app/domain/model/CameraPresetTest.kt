package com.flashcam.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPresetTest {
    @Test
    fun exposesFourNamedCameraLooks() {
        assertEquals(4, CameraPreset.entries.size)
        assertEquals(
            listOf("Classic Digi", "Y2K Night Flash", "Warm Film", "Cool Retro"),
            CameraPreset.entries.map { it.displayName }
        )
    }

    @Test
    fun flashModesCoverAutomaticForcedAndDisabled() {
        assertEquals(3, FlashMode.entries.size)
        assertTrue(FlashMode.entries.containsAll(listOf(FlashMode.AUTO, FlashMode.ON, FlashMode.OFF)))
    }
}

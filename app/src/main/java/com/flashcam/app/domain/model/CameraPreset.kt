package com.flashcam.app.domain.model

enum class CameraPreset(val displayName: String) {
    CLASSIC_DIGI("Classic Digi"),
    Y2K_NIGHT("Y2K Night Flash"),
    WARM_FILM("Warm Film"),
    COOL_RETRO("Cool Retro")
}

enum class FlashMode {
    AUTO,
    ON,
    OFF
}

# FlashCam for Android

A native Kotlin + Jetpack Compose retro digital camera. The project is being built in staged increments.

## Product direction
- CameraX live viewfinder with rear/front camera, zoom, and Auto / On / Off flash controls.
- Four original camera profiles: Classic Digi, Y2K Night, Warm Film, and Cool Retro.
- Optional orange-red date stamp and a lightweight recent-shot roll.
- Processed photos saved to `Pictures/FlashCam` through MediaStore.
- **Automatic AI enhancement:** every captured image enters a background enhancement queue. The app keeps the original, applies the selected local camera look, submits an enhancement request to a secure backend, and saves the enhanced result when available. If the network or service is unavailable, it saves a local-look fallback and can retry later.
- Gallery import and optional daylight/night flash enhancement.

## Architecture
```
app/
  src/main/
    java/com/flashcam/app/
      data/
        camera/       CameraX binding, capture and flash/zoom controls
        gallery/      MediaStore writer and photo picker
        presets/      Preset definitions and image processing
        ai/           Retrofit API, DTOs and enhancement queue
      domain/
        model/        CameraPreset, FlashMode, Shot
        repository/   Capture and enhancement contracts
        usecase/      Capture, process, enhance and save use cases
      ui/
        camera/       Viewfinder, controls and preset selector
        gallery/      Recent shots and import UI
        theme/        Compose theme
      MainActivity.kt
    res/
```

### Processing flow
1. Capture an original image with CameraX.
2. Apply the selected on-device preset and optional date stamp.
3. Enqueue AI enhancement without blocking the viewfinder or next capture.
4. Preserve the original; save the enhanced output to MediaStore when successful.
5. On failure/offline, save the local processed image and retain a retryable job.

### AI service security
The Android app will call an authenticated HTTPS backend. Provider credentials (including any image API key) must live on the backend, never in the APK. Enhancement should be opt-in/configurable in settings, disclose that images are uploaded, and offer a local-only mode. The default product workflow requested is automatic enhancement for every shot.

## Build requirements
- Android Studio with JDK 17
- Android Gradle Plugin and Kotlin versions defined in the version catalog
- Android device/emulator with camera support for live capture

## Current milestone
Step 1: project foundation, dependencies, manifest and package architecture. Camera UI and capture implementation follow in later milestones.

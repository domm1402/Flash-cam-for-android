# FlashCam for Android

A native Kotlin + Jetpack Compose retro digital camera.

## Product features

- CameraX live viewfinder with rear/front camera switching, hardware zoom and still-photo flash modes.
- Four original camera profiles: Classic Digi, Y2K Night, Warm Film and Cool Retro.
- Local image processing with preset color treatments and an optional orange-red date stamp.
- Original camera capture and processed image saved to `Pictures/FlashCam` using MediaStore.
- Android Photo Picker import; imported originals remain untouched and a processed copy is saved.
- WorkManager enhancement queue. Cloud upload requires explicit user consent and a configured HTTPS backend; without either, the local retro result remains saved.
- AI results are saved as additional images so the source and local edit are retained.

## Architecture

```
app/src/main/java/com/flashcam/app/
  data/
    ai/          Retrofit API contract and WorkManager enhancement worker
    gallery/     MediaStore saver and Photo Picker integration
    presets/     Bitmap color processing and date stamp
  domain/model/  CameraPreset and FlashMode
  ui/camera/     CameraX preview and Compose camera controls
  MainActivity.kt
backend/         HTTPS AI endpoint contract and deployment notes
```

## Build

- Android Studio with JDK 17
- Android Gradle Plugin 8.13.2 / Gradle 8.13
- Android SDK 36
- Android device/emulator with camera support

The repository includes a GitHub Actions workflow that runs `gradle testDebugUnitTest assembleDebug` on pushes and pull requests, then uploads the debug APK artifact.

## AI backend setup

Set the private Gradle project property `AI_API_BASE_URL` to your HTTPS backend base URL (ending in `/`). See [backend/README.md](backend/README.md) for the multipart endpoint contract. Never put a model-provider key in the Android app.

On first use, the app asks whether the user permits photo uploads to the configured server. Declining keeps processing local. A successful AI response is stored as a separate `FlashCam_AI_*.jpg` photo.

## Milestones

- [x] Step 1 — project foundation, dependencies and manifest.
- [x] Step 2 — retro Compose camera interface.
- [x] Step 3 — CameraX live preview, capture, flash/zoom/camera controls, local preset processing, date stamp and MediaStore saving.
- [x] Step 4 — Android Photo Picker import, Retrofit API contract, consent-gated WorkManager enhancement queue and local fallback.
- [x] Step 5 — recent-shot gallery browser with photo opening.
- [x] Step 6 — persistent camera settings and AI upload-consent controls.
- [x] Step 7 — WorkManager enhancement queue status and retry for failed jobs.
- [x] Step 8 — tactile shutter feedback and live preview preset tint.
- [x] Step 9 — camera executor cleanup and basic control accessibility semantics.
- [x] Step 10 — JUnit model tests, CI debug build and APK artifact upload workflow.

## Current limitations

- The AI backend is an integration contract, not a hosted service. Actual cloud enhancement requires deploying a compatible HTTPS endpoint and configuring `AI_API_BASE_URL`.
- The live preview uses a subtle preset tint; the full-strength bitmap color treatment is applied to captured/imported photos.
- The project has CI configured, but a successful Android build must be confirmed by the Actions run on GitHub before treating the app as release-ready.

# Adit Android

Native Android MVP built with plain Java and Android framework widgets (no
AppCompat or Compose dependency).

## Included in this milestone

- Cover gallery with Reel, Story and YouTube categories.
- Editable title/subtitle, gallery image picker, PNG export.
- Brightness, contrast, saturation and warmth adjustments.
- Pop, fade and slide motion previews.
- Persian/Arabic RTL caption generation from text or the device speech
  recognizer.
- SRT, WebVTT and animated ASS export.

## Build

Use JDK 17 and Android SDK platform 35:

```bash
cd android
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
gradle :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

The repository workflow `.github/workflows/adit-android.yml` performs the same
build on GitHub Actions and uploads the APK as an artifact.

## Current limits

This is an MVP, not a complete replacement for Sorelo. Caption timings are
estimated until a real speech-to-text/word-timestamp provider is connected.
Speech recognition depends on the device and its installed recognition
service. Video editing, AI image generation and cloud publishing are not
included yet.

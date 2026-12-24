# Adit Android

Native Android editor built with Java, Android framework widgets, FFmpegKit and
Vosk. It is an independent Sorelo-inspired product, not an official Sorelo
clone or a wrapper around the HTML gallery.

## Included tools

### Covers and motion

- 43 editable Reel, Story, YouTube-thumbnail and image-post presets.
- Gallery image import, title/subtitle editing, color adjustment, PNG export.
- On-device ML Kit subject segmentation for removing an image background, with a
  restore-original control. It requires Android API 24+ and Google Play services;
  the model may be downloaded on first use. For best results use a sharp image at
  least 512×512 pixels.
- Pop/fade/slide motion preview and a real three-second MP4 motion render.
- PNG/JPEG sharing through `FileProvider` and saving to Pictures/Movies.

### Captions and STT

- All 41 native caption styles from the Python catalog, with editable text and
  highlight colors, word-level or line-level SRT/WebVTT/ASS export.
- Persian and Arabic RTL text, joined-letter shaping through Android text
  layout/libass, per-word text and timestamp editing.
- Offline Vosk transcription for Persian, English and Arabic media. The model
  is downloaded once, then recognition runs on the device and returns real
  per-word `start`/`end` timestamps.
- Microphone recording followed by Vosk transcription, or direct transcription
  of an imported audio/video file.
- Text-only captions remain available for design previews; they are explicitly
  labeled as estimated rather than presented as real STT.

### Video editing

- Accurate trim and split, multi-clip import, reorder/remove and concat.
- Natural/Enhanced/Creative color looks, manual color controls, mono/vintage/
  cool/sharpen filters, center crop and blurred-background Fit.
- Voice cleanup, silence removal, music import/add, PNG sticker overlays.
- Fade/slide/circle/dissolve/warp transitions between two clips.
- ASS burn-in, optional resolution/padding and frame-rate export, MP4 sharing
  and saving to Movies/Downloads.

### AI and publishing

- AI Studio for editable caption/hashtag drafts, auto-edit/color/widget
  suggestions and AI image generation through the keyless Pollinations Classic
  HTTPS endpoints.
- Editable multi-platform Publish Kit for Instagram, TikTok, LinkedIn, X and
  Telegram, with copy/save/share actions.
- Direct user-initiated sharing to installed mobile apps. The user selected
  mobile-app sharing; the app does not silently upload media to a cloud service.
  If the selected app is not installed, the normal Android share sheet opens.

## Privacy and external services

- Vosk model archives come from `alphacephei.com/vosk/models`; downloads are
  size-capped and extracted with a zip-slip check. Persian is about 47 MB,
  English about 40 MB and Arabic about 318 MB.
- AI text/image requests are only made after the user presses a generation
  button. The UI warns that prompt content is sent to Pollinations. The free
  classic API is rate-limited and best-effort; a 402/429 response is shown to
  the user rather than hidden.
- No API keys are embedded in source or URLs. No media is uploaded silently.
- ML Kit subject segmentation uses Google Play services to obtain its model when
  needed. The selected image is processed on the device; Adit does not upload it
  to a cloud editing service. Model availability still depends on Play services.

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

The current native build uses the `arm64-v8a` ABI because the maintained
FFmpegKit binaries are 64-bit. The GitHub Actions workflow runs the Java unit
tests and `assembleDebug`, uploads the APK as `adit-debug-apk`, updates the
branch copy when it is below Git's blob limit, and publishes the complete APK
as the `adit-debug` release asset when necessary.

## Verification boundary

CI compilation, Java unit tests and APK ZIP integrity are checked. A physical
device/emulator install and end-to-end media/STT/AI network test have not been
performed in this environment, so those runtime paths should be tested on the
target device before release. The ML Kit model-download and segmentation result
also need a device test with Google Play services. Advanced Sorelo features such
as pixel-perfect all-layer editing and every proprietary widget are not claimed
as completed.

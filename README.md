# Ayu Player

Offline-first Android media player starter with separate Audio and Video library modes, local MediaStore discovery, Media3 playback and a glass-inspired Jetpack Compose interface.

## Build on GitHub from your phone

1. Open **Actions** in this repository.
2. Choose **Build Ayu Player APK** and tap **Run workflow**, or push a commit to main.
3. Download the **AyuPlayer-APK** artifact from the completed run, extract the ZIP and install app-debug.apk.

The workflow generates the Gradle 8.9 wrapper in the cloud, then runs ./gradlew assembleDebug. This avoids checking in a wrapper JAR manually.

## Important implementation limits

This is a functional first release foundation, not the entire requested feature set. Media3 uses device codecs and extractors, so codec/container, HDR, 4K and high-bitrate support varies by hardware. The current build includes local audio/video browsing, Media3 playback service, mode switching, basic seek/play/pause, shuffle/repeat and glass-inspired Compose controls. Advanced EQ DSP, track/subtitle selection, external subtitle import, PiP, gesture HUD, persistent resume history, album artwork extraction and waveform visualization are not implemented in this version.

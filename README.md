# VR Soundboard (Quest 2 Android project)

This is an Android Studio starter project for a Quest 2 soundboard. It includes original synthesized sample effects, category filters, favorites, audio import, master volume, stop-all, and USB audio output detection/routing.

## Important microphone limitation
An APK cannot, by itself, inject its playback into the microphone stream used by another Quest app. This project does **not** claim to provide virtual-microphone injection or microphone passthrough. USB output detection is included as a foundation for testing with a compatible external audio mixer/interface. The exact hardware routing must be verified on the headset before buying hardware.

## Build
1. Open this folder in Android Studio.
2. Let Gradle sync and install the Android SDK platform 35 if prompted.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. The debug APK will be in `app/build/outputs/apk/debug/`.

The build environment used to prepare this source did not have the Android SDK/Gradle installed, so no compiled APK is included.

## Included sample sounds
All WAV samples are original synthesized effects made for this project (airhorn-style blast, boing, laser zap, record scratch, cartoon pop, rimshot, applause). Import your own audio through the app's Import Sound button.

## Build automatically on GitHub
A GitHub Actions workflow is included at `.github/workflows/build-apk.yml`.
Upload this project to a GitHub repository, then open **Actions → Build VR Soundboard APK → Run workflow**. When it finishes, open the run and download the `VR-Soundboard-debug-apk` artifact. The same workflow also runs on pushes to `main` or `master`.

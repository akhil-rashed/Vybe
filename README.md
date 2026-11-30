# Vybe — offline music player (Android)

Kotlin · Jetpack Compose · Material 3 · Media3 ExoPlayer + MediaSession · Room · MVVM

## Build the APK on GitHub
1. Create a repo and upload everything in this folder (keep the structure).
2. GitHub → Actions → "Build Vybe debug APK" → Run workflow (manual only, no auto-run on push).
3. When it finishes, download `Vybe-debug-apk` from the run's Artifacts.

## Local build
Needs JDK 17 + Android SDK 34. Run `gradle assembleDebug` (Gradle 8.9).
To create the wrapper once: `gradle wrapper --gradle-version 8.9`.

## Structure
```
.github/workflows/build.yml          manual APK build
app/build.gradle.kts                 app dependencies
app/src/main/AndroidManifest.xml
app/src/main/res/                    launcher icons (from your logo), theme
app/src/main/java/com/vybe/app/
  MainActivity.kt                    permissions + navigation shell
  VybeApp.kt                         Application
  data/    Models, Db (Room), MediaRepository (MediaStore), Prefs, Util (A–Z index, LRC)
  playback/ PlaybackService (ExoPlayer + MediaSession), Fx (EQ/bass/gain), SleepTimer
  ui/      MainViewModel, Screens, NowPlaying, Equalizer, Components, theme/Theme.kt (brand colors)
```

# Music Client (Full Kotlin App)

Complete borderless tonal-grey YouTube Music client built with Kotlin, Jetpack Compose, Media3/ExoPlayer, Coil, OkHttp, and DataStore.

## What's included
- **YouTube Music InnerTube client (`data/InnerTubeClient.kt`)**: live search, home mood feeds, audio stream resolution, and synced lyrics from LRCLIB.
- **Background audio engine (`player/MusicService.kt`, `player/PlayerController.kt`)**: Media3 `MediaSessionService` + ExoPlayer with lock-screen/notification controls.
- **Persistent library & settings (`data/AppPreferences.kt`)**: DataStore saving your liked songs, theme (dark/light/follow phone), plain surfaces, button colour swatch, B&W pills, floating tab bar, and nav label toggle.
- **UI (`ui/`)**: Prism-inspired layout, squircle Coil artwork covers, background-free dancing bars, and softly rounded Play/Pause/Skip icons.

## Notes
- Add `outfit_regular.ttf` and `outfit_medium.ttf` under `app/src/main/res/font/` and swap `AppFontFamily` in `ui/Theme.kt` to bundle the Outfit font.
- YouTube occasionally changes InnerTube player signatures; if a specific stream returns cipher-protected, the app surfaces a clear status pill.

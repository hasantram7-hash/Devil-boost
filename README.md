# DevilBoost — Apple iOS Frosted Glass Game Booster & Side-Edge Control Center

DevilBoost is a minimal dark-only Kotlin & Jetpack Compose gaming launcher and side-edge in-game Control Center engineered with MVVM + Clean Architecture, Hilt, Room, Preferences DataStore, `dev.chrisbanes.haze` frosted backdrop blur, and real Android hardware APIs.

## Architecture Overview

```text
app/src/main/java/com/example/
├── DevilBoostApp.kt                     # Hilt application & notification channels
├── MainActivity.kt                      # Edge-to-edge host: Splash -> Permissions -> 3-Tab Shell
├── core/
│   ├── di/AppModule.kt                  # Hilt DI providers
│   └── model/Models.kt                  # Domain models (HandleSide, CrosshairConfig, ClipMediaItem)
├── data/
│   ├── local/                           # Room v3 (GameProfile, GameSession) + Preferences DataStore
│   ├── repository/DevilBoostRepository.kt
│   └── system/
│       ├── BoostEngine.kt               # Real RAM cleanup & killBackgroundProcesses
│       ├── DeviceMonitor.kt             # RAM, Battery Temp °C, Choreographer FPS
│       ├── ForegroundGameWatcher.kt     # UsageStatsManager foreground app detection
│       ├── GameDetector.kt              # Installed CATEGORY_GAME + user-pinned apps
│       ├── GameModeController.kt        # GameManager modes, DND Focus, Brightness & Media Volume
│       ├── MediaRecordingsRepository.kt # MediaStore Movies/DevilBoost & Pictures/DevilBoost clips
│       └── SoundAndHapticFeedback.kt    # Tactile haptics & subtle capsule sound pulse
├── service/
│   ├── MediaProjectionActivity.kt       # Runtime screen capture permission trampoline
│   ├── OverlayComposePanel.kt           # Curved Side Edge Handle & slide-out iOS Control Center
│   ├── OverlayPanelService.kt           # Android 13/14 FGS (specialUse | mediaProjection)
│   └── ScreenCaptureEngine.kt           # Screenshot (Pictures/DevilBoost) & MP4 Recorder (Movies/DevilBoost)
└── ui/
    ├── components/DevilVectorIcons.kt   # Pro Crosshair reticles (Dot, Plus +, Circle, T-Reticle)
    ├── splash/SplashScreen.kt           # 1.0s iOS Frosted Glass Capsule reveal ("DEVIL / BOOST")
    ├── onboarding/PermissionsOnboardingScreen.kt # 1-screen iOS grouped permission sheet
    ├── home/                            # Boost Card (RAM, Temp °C, Boost Ring) & 3-column Games Grid
    ├── gallery/                         # Clips tab (Videos & Screenshots playback, share, delete)
    ├── settings/                        # Side Edge Handle (Left/Right, position, opacity) & iOS Glass settings
    ├── navigation/DevilBoostNavGraph.kt # 3-Tab floating iOS glass pill switcher (Games, Clips, Settings)
    └── theme/                           # Obsidian #000000, Frosted #1C1C1E (72%), 0.6.dp specular hairline
```

## Build Instructions

```bash
gradle assembleDebug
```

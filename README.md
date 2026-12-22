# FORGE

Native Android workout, cardio, body-recomposition, progress-photo, and live global radio companion built with **Kotlin + Jetpack Compose + Material 3 + Room + CameraX + WorkManager + Media3 ExoPlayer**.

Designed for **AMOLED / OLED** phones (tuned and verified directly on a **Pixel 4, 1080×2280 @ 440 dpi, 90 Hz**) with zero ads, zero tracking, zero bloat, and deterministic local exports readable by AI coding/fitness agents (Antigravity, Claude Code, Codex, Gemini, ChatGPT).

## Download

Grab the latest signed release APK (`app-release.apk`, **4.28 MB**) from [GitHub Releases](https://github.com/ANlRUDH/FORGE/releases/latest).

- **SHA-256:** `4665105F479525ACFADA0BB31D853855356F34294809C614847EBC552137AA93`
- **Package:** `com.attan.forge` (`minSdk 26`, `targetSdk 35`)

## Highlights

- **Exact 6-Day PPL + Rest Blueprint:** Mirrors the full plan (`Wed` → `Tue`), including warmup sets (`1a/1b/1c` Deadlift), **Day 4 Arm Priority**, **2-RIR elbow tendon rule** on forearm/arm-wrestling moves, and a **10-week cardio progression** with shin-splint incline swaps.
- **46 Biomechanical Animations & Muscle Map:** Custom Canvas animations with grounded posture, `0.5× / 1× / 1.5×` speed, pause, scrubber, breathing cues, and 9 dedicated cooldown stretches.
- **Live Workout Coach:** `keepScreenOn`, auto rest timer + foreground countdown notification, plate calculator, tap-to-edit exact weight (`±1.25 kg` micro-plates), previous-session lift context (`Last: 60kg×8`), PR detection, and XP/ranks.
- **Progress Photo Studio (6 Reference Poses):** Animated pose guides, translucent CameraX ghost overlay of your previous shot, hands-free `OFF/3s/5s/10s` self-timer with audio ticks + flash, before/after comparison slider, and storage-saving gallery move (`MediaStore.createDeleteRequest` on Android 11+).
- **Dual Radio System (Zero Short Loops):**
  - **Workout Radio (24/7):** 4 English/core gym stations (**Phonk Nation**, **Workout Rock**, **Beat Blender**, **Groove Salad**) + 4 global stations (**Afrobeat N1**, **Rahbaniyat**, **Hotmix Rap FR**, **Japan Hits**) + **Local Offline Mixes** folder + SomaFM **64k AAC Data Saver**.
  - **Daily World Radio Roulette:** **84 live-verified countries** (1 music station per country per day), strictly **no mid-session skip** (Play/Stop only), persistent **missed-station retry queue**, and **1–5★ country ratings** exported for AI analysis.
- **4 Themes:** `AMOLED` (pure `#000000`), `Obsidian`, `Light`, and **`Flag`** — an animated waving country flag tint driven by today's World Radio country.
- **7-Day Soft-Delete Recovery Vault:** Reset clears the app immediately while preserving logs & photos privately inside app storage for 7 days (restore in Settings; auto-purged after 7 days or immediately on uninstall).
- **Silent Agent-Readable Exports:** Automatically writes 7 structured UTF-8 files (`FORGE_SUMMARY.md`, `forge_state.json`, `forge_daily_log.csv`, `forge_sets.csv`, `forge_measurements.csv`, `world_radio_ratings.csv`, `AGENT_README.md`) to `/sdcard/Documents/ForgeWorkout/` and app-external `agent_export/`.

## Documentation

- **[DOCUMENTATION.md](DOCUMENTATION.md)** — Complete technical, feature, audio, animation, theme, data-schema, build, and troubleshooting reference.
- **[AGENT_LOG_SCHEMA.md](AGENT_LOG_SCHEMA.md)** — Concise schema reference for AI agents consuming FORGE exports.

## Quick Build & Install

```powershell
# Build release APK (Java 21 + Android SDK 35 required)
./gradlew testDebugUnitTest assembleRelease

# Install onto a connected Android device via adb
adb install -r app/build/outputs/apk/release/app-release.apk
```

> **Windows Note:** If your workspace path contains a comma (e.g., `APPSC,SSCCGL`), keep `ksp.useKSP2=true` in `gradle.properties` and `exportSchema = false` in `ForgeDatabase.kt` so KSP parses plugin options cleanly.

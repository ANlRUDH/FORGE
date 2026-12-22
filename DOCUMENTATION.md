# FORGE — Complete Documentation

Complete user guide, architecture reference, audio catalog, data schema, build instructions, and operational notes for **FORGE** (`com.attan.forge`).

---

## Table of Contents

1. [Overview & Release Info](#1-overview--release-info)
2. [Workout & Recomposition Plan](#2-workout--recomposition-plan)
3. [Screens & User Flows](#3-screens--user-flows)
4. [Animation & Visual Systems](#4-animation--visual-systems)
5. [Audio & Dual Radio Architecture](#5-audio--dual-radio-architecture)
6. [Themes Including Waving Country Flag](#6-themes-including-waving-country-flag)
7. [Gamification, Humor & Notifications](#7-gamification-humor--notifications)
8. [7-Day Soft-Delete Recovery Vault](#8-7-day-soft-delete-recovery-vault)
9. [Agent-Readable Exports & Two-Way Patches](#9-agent-readable-exports--two-way-patches)
10. [PC Sync & Photo Offloading Scripts](#10-pc-sync--photo-offloading-scripts)
11. [Database Schema (Room)](#11-database-schema-room)
12. [Project Structure (All 37 Kotlin Files)](#12-project-structure-all-37-kotlin-files)
13. [Tech Stack, Dependencies & Permissions](#13-tech-stack-dependencies--permissions)
14. [Build, ProGuard/R8, Tests & Verification](#14-build-proguardr8-tests--verification)
15. [Known Notes & Troubleshooting](#15-known-notes--troubleshooting)

---

## 1. Overview & Release Info

| Property | Value |
| :--- | :--- |
| App Name | **FORGE** |
| Application ID | `com.attan.forge` |
| Version | `1.0.0` (`versionCode = 1`) |
| `minSdk` / `compileSdk` / `targetSdk` | `26` (Android 8.0) / `35` (Android 15) / `35` |
| Latest Release APK | `app-release.apk` — **4,492,756 bytes (4.28 MB)** |
| APK SHA-256 | `4665105F479525ACFADA0BB31D853855356F34294809C614847EBC552137AA93` |
| Minification | R8 enabled (`isMinifyEnabled = true`, `isShrinkResources = true`) |
| Primary Test Device | Google **Pixel 4** (`flame`, Android 13 / API 33, `1080×2280 @ 440 dpi`, 90 Hz OLED) |
| Secondary Verification | Android Emulator `Pixel_Test` (Android 16 / API 36, `1080×1920 @ 420 dpi`) |
| Typography | Static TTFs: `Outfit` (500–800), `Plus Jakarta Sans` (400–700), `JetBrains Mono` (500–700) |
| App Icon | 1024×1024 supersampled brushed-titanium + kinetic-lime forged `F` barbell emblem (`mipmap-{mdpi..xxxhdpi}` + adaptive `mipmap-anydpi-v26`) |

---

## 2. Workout & Recomposition Plan

All exercises, warmup ramps, weights, rep ranges, rest timers, cardio progressions, and logging enums are seeded 1:1 in [`WorkoutPlanSeed.kt`](app/src/main/java/com/attan/forge/data/seed/WorkoutPlanSeed.kt).

- **Plan Start Date:** `2026-12-23` (Wednesday) — configurable in **Settings & Audio → Targets & Start Date**.
- **Weekly Cycle (`Wed` → `Tue`):**
  - **Day 1 (Wed) — Pull:** Deadlift (`1a` 30 kg warmup, `1b` 45–50 kg warmup, `1c` 3×5–6 @ 60 kg working), Lat Pulldown, Seated Cable Row, Chest-Supported Row, Face Pulls, Bicep Curls + Zone 2 Cardio.
  - **Day 2 (Thu) — Push:** Flat Bench Press first, shoulders, triceps + Jog/Interval progression.
  - **Day 3 (Fri) — Legs + Core:** Leg Press, RDL, hamstrings, calves, core + Low-impact Zone 2 (no Stairmaster before leg days).
  - **Day 4 (Sat) — Pull (Arm Priority):** Reordered so **Bicep Curls & Hammer Curls run first while fresh**, followed by back compounds, forearm/arm-wrestling accessories + Jog/Interval progression.
  - **Day 5 (Sun) — Push (Arm Priority):** Heavy compound press 1st, **Overhead Tricep Extension 2nd while fresh**. The UI toggle was intentionally removed; fresh installs default to `day5OhpFirst = false` (`Bench First → OH Tricep 2nd → Incline DB → OHP`). Existing DataStore values (`true` = `OHP First → OH Tricep 2nd → Bench`) remain honored and patchable via `forge_plan_override.json`.
  - **Day 6 (Mon) — Legs + Core:** Posterior chain & core focus + Low-impact Zone 2.
  - **Day 7 (Tue) — Full Rest & Recovery.**
- **Tendon Safety Rule:** Elbow tendon score `<= 5/10` activates **Tendon Caution Mode** banner & reminders to keep **2–3 RIR** on wrist curls, strap pronation, and reverse EZ curls.
- **10-Week Cardio Progression:** Week 1–2, Week 3–4, Week 5–6, Week 7–8, Week 9–10. Jog days (`D2, D4, D5`) include a **Shins?** quick swap to Incline Walk Zone 2. Optional Cardio 2 finisher shows a skip nudge once an active session hits 80–90 minutes.
- **Exact `workoutDone` Values:** `"Y" | "Partial" | "Rest" | "Missed" | ""` (matching spreadsheet validation).
- **Daily Targets (editable in Settings):** `2200 kcal`, `140 g protein`, `9000 steps`.
- **Weekly Measurements:** Cold, unpumped Wednesday morning fasted tape checks (`waist`, `chest`, `upperArm R/L`, `forearm R/L`, `thigh R` in `cm`).

---

## 3. Screens & User Flows

Bottom navigation uses a crisp 4-tab opaque AMOLED pill bar with a vertical fade scrim: **`Today | Plan | Log | Stats`**. Settings opens from the gear icon in the top-right of `Today`.

### 3.1 `Today` (`TodayScreen.kt`)
- **Top Header:** Plan countdown/week date, `FORGE` wordmark, streak flame (`Nd`), comeback shields, and Settings gear.
- **XP Level Strip:** Rank title, level badge, total XP, and progress bar.
- **Daily World Radio Roulette Card:** Compact card with animated `MiniWavingFlag`, `TODAY'S COUNTRY · X/84` (or `RETRY FROM QUEUE`), country name + live song title, and **only a Play / Stop button** (no skip). Unlocks an inline **1–5★ rating strip** once played today.
- **7-Day Split Selector (`D1`–`D7`, Wed→Tue):** Shows active day outline and `✓` checkmarks for days completed in the current Wed–Tue training week.
- **Hero Workout Card:** Compact live animated preview (`96dp`), duration estimate, exercise preview chips (tap to open full form guide), and **`START / RESUME`** CTA sized to sit cleanly above the bottom tab bar even when the World Radio rating strip is expanded.
- **Coach One-Liner, Progression Alerts & Tendon Alerts:** Context-aware dry humor, one-tap weight upgrades (`LEVEL UP READY`), and `<= 5/10` elbow caution callout.
- **Morning / Evening Rings:** Live completion rings for Morning (`Weight · Sleep`) and Evening (`Macros · Steps`).
- **Unified `NEEDS YOUR TAP TODAY` Checklist:** Highlights every unfilled item (baseline Day 0 / 3-day photos, morning weight/sleep, Wednesday measurements, evening macros/steps). Turns into a green `"All check-ins locked in today"` confirmation card once complete.

### 3.2 `Plan & Library` (`PlanScreen.kt`)
- **6-Day Split:** Full card per day (`Wed`–`Tue`) with exercise rows, prescriptions, rest times, quick animation previews, and `START` button (Day 5 toggle removed for a cleaner layout).
- **Cardio Plan:** Full 10-week progression with active week highlighted.
- **Animations Library:** Single-line search bar with clear (`×`) button, category filter pills (`ALL`, `PULL`, `PUSH`, `LEGS`, `FOREARM`, `CORE`), always-visible exercise count (`26 animated exercises`), and full form detail sheets.

### 3.3 `Daily Log` (`LogScreen.kt`)
- **Daily Check-In:** `‹` / `Yesterday` / `Today` / `Day 1` / `›` date switcher for easy backfilling, Morning (`weight`, `sleep`, 7-day rolling avg), Evening (`kcal`, `protein`, `steps`, `Y/Partial/Rest/Missed` selector, cardio summary), 1–10 sliders (`Energy`, `Soreness`, `Elbow`), trigger chips, notes, and `SAVE DAILY LOG`.
- **Measurements:** Cold unpumped cm inputs, **empty-save guard** (disabled until at least 1 measurement is entered), history cards, and safe baseline-vs-latest `DeltaChip` math (no early-return bug when waist baseline is missing).
- **28-Day Sheet:** Scrollable ledger showing key numbers, photo-due badges (`📸 6 POSES`), and status pills; tap any day to edit it.

### 3.4 `Stats & Trophies` (`ProgressScreen.kt`)
- **KPI Grid:** Workouts completed, Total Volume lifted, Weight Delta, Elbow Score.
- **Progress Photo Studio Entry Card:** Shows shot count and launches full-screen studio.
- **Tape Measurements Snapshot:** Waist, Arm R/L, Forearm R/L, Chest with recomposition-aware delta coloring.
- **Body Weight & 7-Day Rolling Avg Chart.**
- **Est. 1RM Lift Strength Curve:** Includes `Deadlift`, `Bench Press`, `Leg Press`, `Overhead Press`, `Bicep Curl`, `Hammer Curl`, `OH Tricep Ext`, `Reverse EZ Curl`, `Wrist Curl`, and `Strap Pronation`.
- **Protein Adherence Bar Chart** (last 7 logged days vs target).
- **Trophy Case:** Unlockable achievements with XP rewards.

### 3.5 `Live Workout` (`LiveWorkoutScreen.kt`)
- Keeps screen awake (`keepScreenOn = true`) while a session is active.
- **Sticky Top Bar:** Minimize (`×`), workout title, live elapsed timer, completed sets counter, quick **Radio Pill** (shows country flag emoji when World Radio is playing, otherwise cycles the 8 gym radios), and `FINISH`.
- **Live Radio Ticker Strip:** Shows station/country, `LIVE`/`WORLD`/`BUFFERING`/`ERROR`, current song title, Pause/Play, **Next Station (hidden during World Radio)**, and Mute.
- **4 Phase Tabs:** `Warmup` → `Lifts` → `Cardio` → `Cooldown`.
- **Lifts Features:**
  - Previous-session performance hint under slot headers (`Last: 60kg×8`).
  - Expandable animated form guide, tendon caution notes, `How to do it` sheet, **`Plate Calc`** barbell visualizer (`PlateCalculatorSheet.kt`), and variation swapper.
  - Set logger rows with `±2.5 kg` quick steppers **plus tap-to-edit Exact Weight dialog** (`±5 / ±2.5 / ±1.25 kg` micro-plate chips + direct numeric entry).
  - Auto-starting floating **Rest Timer Bar** with circular progress ring, `-15s / +15s / SKIP`, and dry-humor tip.
- **Cardio (`TreadmillCardioPlayer.kt`):** Driven by the 10-week table, live treadmill animation with dynamic incline tilt, **Shins?** incline swap on Day 5, selectable RPE chips (`RPE 5 · Easy`, `RPE 6 · Zone 2`, `RPE 8 · Hard`), **Skip Interval** button, and accurate elapsed-minute logging when the timer ran ≥ 1 min.
- **Finish Dialog:** Energy, Freshness, Elbow sliders + optional **World Radio 1–5★ rating** (if played today and still unrated) + notes. Celebration dialog remembers a single quote per finish summary (no recomposition re-roll).

### 3.6 `Progress Photo Studio` (`PhotoStudioScreen.kt`)
- **6 Reference Poses** including sub-shots (`Side Relaxed R/L`, `Forearm Close-Up Pronated/Neutral`), `X/6 TODAY` badge, and Baseline Day 0 highlight.
- **Animated Pose Reference Card** + **CameraX Ghost Overlay** (`Outline` toggle + previous-photo opacity slider + flip camera).
- **Hands-Free Self-Timer:** `OFF / 3s / 5s / 10s` with big center countdown numeral, audio beep ticks, cancel-on-tap, and capture flash.
- **`BackHandler`:** Pressing Android Back closes only the camera view instead of leaving the studio.
- **Storage-Saving Design:** Photos save directly to `getExternalFilesDir(null)/progress_photos/` (zero duplicates, readable over `adb pull`, wiped on uninstall). Gallery imports call `MediaStore.createDeleteRequest` on Android 11+ to offer moving/removing the gallery copy. Shots offloaded to PC show gracefully as **`On PC ✓`**.
- **Before/After Compare Slider** whenever 2+ local shots exist for a pose/sub-shot.

### 3.7 `Settings & Audio` (`SettingsSheet.kt`)
- **7-Day Recovery Vault Banner** (only visible when a reset archive exists) with one-tap **Restore**.
- **Display Theme Picker:** `AMOLED | Obsidian | Light | Flag`.
- **Workout Radio (24/7):** Live status strip, 2-column station grid with color-coded badges (`AD-FREE`, `EN ROCK`, `AFRICA`, `ARABIC`, `EUROPE`, `JAPAN`), **Local Offline Mixes** folder row with rescan button, **Data Saver (64k AAC on SomaFM)** toggle, and persisted Volume slider.
- **Experience & Reminders:** Toggles for Funny Check-In Notifications, Sound Effects, Haptics, and Auto-start Rest Timer.
- **Targets & Start Date:** Editable kcal, protein, steps, and `yyyy-MM-dd` plan start date.
- **Reset Logged Data:** Soft reset into the 7-day vault with confirmation dialog.

---

## 4. Animation & Visual Systems

- **`ExerciseAnimator.kt`:** 46 custom biomechanical Canvas animations using a **square virtual viewport** (`boxSize = minOf(w, h) * 1.06f`) so front-view exercises never stretch horizontally on compact cards. Includes grounded `footOnFloor()` sneakers, fixed head-neck anchoring (`SEATED_CABLE_ROW`, `CARDIO_WALK_JOG`, `CARDIO_BIKE`, `CARDIO_ELLIPTICAL`, squats), props (racks, walls, mats, bikes, resistance bands), and **9 unique cooldown stretch poses** (`STRETCH_BACK`, `STRETCH_BICEP`, `STRETCH_SHOULDER`, `STRETCH_HAMSTRING`, `STRETCH_CHEST`, `STRETCH_TRICEP`, `STRETCH_HIP_FLEXOR`, `STRETCH_QUAD`, `STRETCH_CALF`).
- **`MuscleMapCanvas.kt`:** Interactive front/back anatomical SVG-style Canvas highlighting primary and secondary target muscles.
- **`PoseGuideAnimator.kt`:** Animated silhouettes for all 6 progress-photo poses and sub-shots (both inside reference cards and as translucent CameraX outlines).
- **`WavingFlagCanvas.kt`:** GPU-friendly `Canvas` sine-wave 3-band flag animation (`WavingFlagBackground` + `MiniWavingFlag`).

---

## 5. Audio & Dual Radio Architecture

All three legacy 4–6 second synthesized `bgm_*.wav` loops (~1.2 MB) were deleted. Playback is powered by **`Media3 ExoPlayer 1.5.1`** inside **`MusicStreamService.kt`** (`foregroundServiceType="mediaPlayback"`):
- Continuous 3–4+ hr / 24/7 HTTPS streaming with `C.WAKE_MODE_NETWORK` (CPU + Wi-Fi lock with screen off).
- Live Icecast ICY `StreamTitle` parsing (strips raw `|| || S || <uuid>` suffixes emitted by stations like Hotmix Rap FR).
- Built-in `handleAudioBecomingNoisy(true)` (auto-pauses when Bluetooth earbuds disconnect) + automatic AudioFocus ducking/pausing on phone calls.
- Platform `android.media.session.MediaSession` for native Android media cards and Bluetooth headphone controls.
- Persistent volume and Data Saver settings in `SharedPreferences("forge_music_prefs")`.

### 5.1 Workout Radio — 8 Live 24/7 Stations (~57 MB/hr each)

| Enum | Station | Vibe / Region | Codec & Data | Badge | Primary URL | Backup Relay(s) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PHONK` | **Phonk Nation** | Heavy drift phonk & bass | 128k MP3 (~57 MB/hr) | `AD-FREE` | `https://radio.mxnticek.eu/listen/phonk/128.mp3` | `https://stream.laut.fm/phonk` |
| `ROCK` | **Workout Rock** | English gym rock & metal | 128k AAC (~57 MB/hr) | `EN ROCK` | `https://radio6.dixi.md/listen/workout_rock/workout.aac` | — |
| `CARDIO` | **Beat Blender** | SomaFM deep house cardio | 128k MP3 / **64k AAC** (~57 / ~29 MB/hr) | `AD-FREE` | `https://ice1.somafm.com/beatblender-128-mp3` | `ice2`, `ice4`, Data Saver `beatblender-64-aac` |
| `COOLDOWN` | **Groove Salad** | SomaFM downtempo cooldown | 128k MP3 (~57 MB/hr) | `AD-FREE` | `https://ice1.somafm.com/groovesalad-128-mp3` | `ice2` |
| `AFRICA` | **Afrobeat N1** | Amapiano & Afrobeats (ZA) | 128k MP3 (~57 MB/hr) | `AFRICA` | `https://streamer.radio.co/s919e54210/listen` | `https://live.afrionde.fr/afrionde8` |
| `ARABIC` | **Rahbaniyat** | 90s Arabic pop & classics (LB) | 128k MP3 (~57 MB/hr) | `ARABIC` | `https://stream.zeno.fm/4g8xck48kfhvv` | `https://stream.zeno.fm/9vrahqqfuuhvv` |
| `EUROPE` | **Hotmix Rap FR** | French hip-hop & beats (FR) | 128k MP3 (~57 MB/hr) | `EUROPE` | `https://streaming.hotmixradio.com/hotmix-rap-fr-mp3?provider=radiobrowser` | `https://live.kissfm.ro/kissfm.aacp` |
| `JAPAN` | **Japan Hits** | Tokyo J-Pop & upbeat hits (JP) | 128k MP3 (~57 MB/hr) | `JAPAN` | `https://quincy.torontocast.com:2020/stream.mp3` | `https://kpop.onlyhit.us/play` |
| `OFFLINE` | **Local Mixes** | Offline folder shuffle (`.mp3`, `.m4a`, `.aac`, `.ogg`, `.flac`, `.wav`, `.opus`) | 0 MB/hr | — | `Android/data/com.attan.forge/files/workout_music/` | — |

### 5.2 Daily World Radio Roulette — 84 Countries

Defined in [`WorldRadioCatalog.kt`](app/src/main/java/com/attan/forge/core/util/WorldRadioCatalog.kt) and scheduled by [`WorldRadioManager.kt`](app/src/main/java/com/attan/forge/core/util/WorldRadioManager.kt):
- **84 unique countries** live-probed via Radio-Browser (filtered to HTTPS music streams; news, talk, sports, and religious stations excluded).
- **One country per day** via a persisted shuffled deck (`forge_world_radio_prefs`). Wraps cleanly with a fresh shuffle after all 84 countries.
- **No mid-session skip:** Home card exposes only Play/Stop; Live Workout ticker hides Next; Notification & `MediaSession` omit Prev/Next (`actions=2`, `PlaybackState` actions `519`).
- **Persistent `missedQueue`:** If today's station errors during playback, it is pushed onto a FIFO `missedQueue` and the app auto-advances to the next country (capped at `5` failovers per tap so offline mode cannot loop forever). On the next day/session, the head of `missedQueue` is retried first and removed only after hitting `Player.STATE_READY`.
- **1–5★ Preference Ratings:** Stored as JSON in `SharedPreferences` (kept safe from R8 stripping via `proguard-rules.pro`) and automatically exported to `world_radio_ratings.csv`, `forge_state.json`, and `FORGE_SUMMARY.md`.

### 5.3 Studio Sound Effects (`SoundPool`, `app/src/main/res/raw/`)

| File | Trigger |
| :--- | :--- |
| `sfx_set_check.wav` | Completing a set |
| `sfx_countdown_tick.wav` | Last 3 seconds of rest timer + Photo Studio self-timer |
| `sfx_rest_done.wav` | Rest timer reaching `00:00` |
| `sfx_cardio_switch.wav` | Treadmill interval phase change / finish |
| `sfx_pr_fanfare.wav` | New Personal Record / restoring archive |
| `sfx_workout_complete.wav` | Finishing & locking in a workout |
| `sfx_photo_shutter.wav` | Saving a progress photo |

---

## 6. Themes Including Waving Country Flag

Defined in [`ForgeTheme.kt`](app/src/main/java/com/attan/forge/core/theme/ForgeTheme.kt):

| Mode | Description |
| :--- | :--- |
| `AMOLED` (default) | Pure `#000000` background, `#0A0C10` surfaces, `#202636` borders, `#CEFF3E` kinetic lime accent. |
| `OBSIDIAN` | Deep charcoal `#0A0B0E` background with `#13151C` surfaces and `#C8F135` lime. |
| `LIGHT` | Clean `#F3F4F8` daylight theme with white cards and `#658E00` accent. |
| `WORLD_FLAG` (`Flag`) | Transparent scaffold background over an animated 3-band waving flag (`WavingFlagBackground`), frosted tinted dark surfaces (`0.88`–`0.90` alpha), and an auto-harmonized high-contrast accent picked from today's World Radio country flag. Updates automatically each day. |

---

## 7. Gamification, Humor & Notifications

- **XP, Levels & Ranks:** XP granted for completed workouts, sets, PRs (`+50` bonus), daily logs, measurements, photos, and achievements. Tracks streak days and **Comeback Shields** (default `2`).
- **Playful Dry Humor (`CoachQuotes.kt`):** Day-specific quotes, rest tips, post-workout celebration lines, and playful reminder copy.
- **Funny Unfilled-Log Reminders (`ReminderWorker.kt`):** WorkManager periodic check every **150 min** (active only `07:00–22:00`, throttled to at most once per category per day via `forge_reminder_flags`):
  - Photos due (`08:00+`, includes Baseline Day 0)
  - Morning weight/sleep (`08:00–12:59`)
  - Wednesday measurements (`09:00–14:59`)
  - Workout check (`17:00–20:59`, skips Day 7 rest)
  - Evening macros & steps (`19:00–21:59`)
- **Rest Timer Foreground Service (`RestTimerService.kt`):** Keeps countdown visible on lockscreen and shade during rest intervals.

---

## 8. 7-Day Soft-Delete Recovery Vault

Implemented in [`ForgeRepository.kt`](app/src/main/java/com/attan/forge/data/repository/ForgeRepository.kt):
- Pressing **Reset Logged Data** inside Settings immediately clears the live Room database and progress photos from the UI, **while archiving a lossless backup** (`forge_state.json`, `meta.json`, raw Room payload, and copied photos) inside app-private `filesDir/reset_archive/archive_<timestamp>/` (plus a JSON mirror in `agent_export/reset_archive/`).
- The vault banner appears in Settings showing counts and days remaining, with one-tap **Restore**.
- Archives older than **7 days** are automatically purged on launch.
- **Uninstalling FORGE deletes the vault immediately** (app-private & app-external directories are wiped by Android).

---

## 9. Agent-Readable Exports & Two-Way Patches

See [`AGENT_LOG_SCHEMA.md`](AGENT_LOG_SCHEMA.md) for the compact schema specification. On every save/finish/rating, `AgentExportManager.kt` atomically writes **7 UTF-8 files** to:
- Public USB/MTP/adb folder: `/sdcard/Documents/ForgeWorkout/`
- App-external mirror: `/sdcard/Android/data/com.attan.forge/files/agent_export/`

| File | Contents |
| :--- | :--- |
| `FORGE_SUMMARY.md` | Human/LLM briefing: KPIs, 7-day avg, last 7 workouts, progression upgrades, elbow flag, recent World Radio country ratings. |
| `forge_state.json` | Full deterministic JSON snapshot (`schemaVersion: "1.0"`). |
| `forge_daily_log.csv` | 1:1 mirror of the original spreadsheet's `Daily Log` tab. |
| `forge_sets.csv` | Flat tidy CSV of every logged set. |
| `forge_measurements.csv` | Weekly cold fasted measurements (`cm`). |
| `world_radio_ratings.csv` | Country-by-country `1–5★` ratings (`date,country_code,country,station_name,rating_1_to_5,note`). |
| `AGENT_README.md` | Self-contained guide alongside exported files for any AI agent. |

**Two-Way Plan Patch (`PlanOverridePayload`):** Agents can generate a `forge_plan_override.json` with `day5OhpFirst`, macro/step targets, and per-exercise weight/variation/note updates, parsed by `ForgeRepository.importAgentPlanOverride()`.

---

## 10. PC Sync & Photo Offloading Scripts

Located in [`scripts/`](scripts/):
- **[`scripts/pull_forge_logs.ps1`](scripts/pull_forge_logs.ps1):** Pulls structured exports from `/sdcard/Documents/ForgeWorkout/` (with fallback to `agent_export/`) into `.\logs\` and prints the top of `FORGE_SUMMARY.md`.
- **[`scripts/sync_and_clean_forge.ps1`](scripts/sync_and_clean_forge.ps1):** Full PC sync workflow designed for phones with tight storage (e.g., Pixel 4):
  1. Pulls structured exports into `GymLogs/latest/` and timestamped `GymLogs/snapshots/<yyyy-MM-dd_HHmm>/`.
  2. Pulls any active 7-day reset archives into `GymLogs/reset_archives/`.
  3. Pulls all progress photos from `Android/data/com.attan.forge/files/progress_photos/` into `GymLogs/photos/`, **verifies exact byte size on PC**, and deletes verified copies from the phone (pass `-KeepPhonePhotos` to skip deletion).

---

## 11. Database Schema (Room)

Database: `ForgeDatabase.kt` (`exportSchema = false`, Room `2.7.0`).

| Table | Entity | Primary Key | Purpose |
| :--- | :--- | :--- | :--- |
| `workout_sessions` | `WorkoutSessionEntity` | `id` (auto) | Active/completed sessions, cardio 1/2, warmup/cooldown checks, volume, PRs, XP, scores |
| `set_logs` | `SetLogEntity` | `id` (auto) | Every warmup/working set (`weightKg`, `reps`, `durationSec`, `rir`, `isPr`, `variation`) |
| `daily_logs` | `DailyLogEntity` | `date` (`yyyy-MM-dd`) | Morning weight, sleep, macros, steps, `workoutDone`, readiness scores, triggers, notes |
| `weekly_measurements` | `MeasurementEntity` | `date` (`yyyy-MM-dd`) | Waist, arms R/L, forearms R/L, chest, thigh (`cm`) |
| `photo_entries` | `PhotoEntryEntity` | `id` (auto) | Pose metadata & file paths for captured/imported shots |
| `achievements` | `AchievementEntity` | `id` | Unlocked trophies and XP granted |
| `exercise_overrides` | `ExerciseOverrideEntity` | `exerciseId` | Progression upgrades and agent patch overrides |

**DataStore Preferences:** `themeMode`, `planStartDate`, `day5OhpFirst`, `targetCaloriesKcal`, `targetProteinG`, `targetSteps`, `hapticsEnabled`, `soundEnabled`, `remindersEnabled`, `autoStartRestTimer`, `comebackShields`.

**SharedPreferences:**
- `forge_music_prefs` — `music_volume`, `music_data_saver`.
- `forge_world_radio_prefs` — shuffled 84-country deck, deck position, today's assigned country, `missedQueue`, explored set, `ratings_json`.
- `forge_reminder_flags` — once-per-day notification throttle flags.

---

## 12. Project Structure (All 37 Kotlin Files)

```text
ForgeAndroid/
├── README.md
├── DOCUMENTATION.md
├── AGENT_LOG_SCHEMA.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── scripts/
│   ├── pull_forge_logs.ps1
│   └── sync_and_clean_forge.ps1
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   │   ├── font/               (11 static TTFs: Outfit, Plus Jakarta Sans, JetBrains Mono)
        │   │   ├── raw/                (7 Studio SFX WAVs)
        │   │   ├── mipmap-*/           (1024px-derived high-res launcher icons)
        │   │   ├── drawable*/          (adaptive icon layers, notification icon)
        │   │   └── values/             (strings.xml, themes.xml)
        │   └── java/com/attan/forge/
        │       ├── ForgeApp.kt                     — App singleton wiring repo, haptics, sounds, workers
        │       ├── MainActivity.kt                 — Edge-to-edge host + Android 13+ notification prompt
        │       ├── core/
        │       │   ├── theme/ForgeTheme.kt         — AMOLED, Obsidian, Light, WORLD_FLAG palettes + typography
        │       │   └── util/
        │       │       ├── CoachQuotes.kt          — Dry humor lines, rest tips, reminder copy
        │       │       ├── FormatUtils.kt          — Dates, week math, plate calc, e1RM, 7-day avg, CSV escape
        │       │       ├── HapticManager.kt        — Tactile haptics for sets, ticks, PRs, cardio switches
        │       │       ├── SoundCueManager.kt      — SoundPool SFX + 8 Gym stations + offline folder scanner
        │       │       ├── WorldRadioCatalog.kt    — 84 live-probed countries with flag palettes & URLs
        │       │       └── WorldRadioManager.kt    — Daily no-skip scheduler, missedQueue, 1–5★ ratings
        │       ├── data/
        │       │   ├── db/
        │       │   │   ├── Entities.kt             — 7 Room entities
        │       │   │   ├── ForgeDao.kt             — Reactive Flow + suspend DAO queries
        │       │   │   └── ForgeDatabase.kt        — Room DB singleton
        │       │   ├── model/
        │       │   │   ├── AgentExportModels.kt    — Serializable export & plan override schemas
        │       │   │   └── PlanModels.kt           — Exercise, slot, cardio, pose & achievement models
        │       │   ├── repository/
        │       │   │   ├── AgentExportManager.kt   — Atomic MediaStore + mirror exporter + ZIP sharer
        │       │   │   └── ForgeRepository.kt      — Central state, stats, PRs, vault, overrides
        │       │   └── seed/WorkoutPlanSeed.kt     — 1:1 Google Sheet plan, 26 guides, 10-wk cardio, 6 poses
        │       ├── service/
        │       │   ├── MusicStreamService.kt       — Media3 ExoPlayer FGS, ICY parser, MediaSession, failover
        │       │   ├── ReminderWorker.kt           — WorkManager funny unfilled-log nudges
        │       │   └── RestTimerService.kt         — Foreground rest/cardio countdown notification
        │       └── ui/
        │           ├── navigation/ForgeNav.kt      — Root scaffold, waving flag bg, 4-tab pill bar, BackHandler
        │           ├── viewmodel/MainViewModel.kt  — Unidirectional UI state & action dispatch
        │           ├── components/
        │           │   ├── ExerciseAnimator.kt     — 46 biomechanical + 9 cooldown stretch animations
        │           │   ├── ExerciseDetailSheet.kt  — Form guide, muscle map, cues, variation swap
        │           │   ├── ForgeComponents.kt      — ForgeCard, pills, rings, odometer text, charts, confetti
        │           │   ├── MuscleMapCanvas.kt      — Front/back muscle targeting diagram
        │           │   ├── PlateCalculatorSheet.kt — Visual barbell plate loader (±1.25 kg supported)
        │           │   ├── PoseGuideAnimator.kt    — Animated pose guides & ghost outlines
        │           │   ├── SettingsSheet.kt        — Vault restore, 4 themes, 8+local radios, toggles, targets
        │           │   ├── TreadmillCardioPlayer.kt— Interactive 10-week interval timer + RPE + Shins swap
        │           │   └── WavingFlagCanvas.kt     — Full-screen waving flag bg + mini flag swatch
        │           └── screens/
        │               ├── today/TodayScreen.kt        — Compact dashboard + World Radio Roulette card
        │               ├── plan/PlanScreen.kt          — 6-day split, cardio table, searchable animations
        │               ├── log/LogScreen.kt            — Daily check-in, measurements, 28-day sheet
        │               ├── progress/ProgressScreen.kt  — KPIs, tape snapshot, e1RM, protein, trophies
        │               ├── progress/PhotoStudioScreen.kt — 6 poses, ghost CameraX, self-timer, compare
        │               └── workout/LiveWorkoutScreen.kt  — Active session logger, rest bar, micro-plates
        └── test/java/com/attan/forge/ForgeEngineTest.kt  — Unit tests for plan, dates, plates, avg, JSON, CSV
```

---

## 13. Tech Stack, Dependencies & Permissions

**Gradle Plugins:** AGP `8.10.1`, Kotlin `2.1.0`, Compose Compiler `2.1.0`, Kotlin Serialization `2.1.0`, KSP `2.1.0-1.0.29`.

**Key Dependencies (`app/build.gradle.kts`):**
- Jetpack Compose BOM `2025.02.00`, Material 3, Material Icons Extended, Navigation Compose `2.8.8`
- AndroidX Core KTX `1.15.0`, Activity Compose `1.10.0`, Lifecycle `2.8.7`
- Room `2.7.0` (`runtime`, `ktx`, `compiler` via KSP2)
- DataStore Preferences `1.1.2`
- Kotlinx Serialization JSON `1.8.0`
- Coil Compose `2.7.0`
- CameraX `1.4.1` (`core`, `camera2`, `lifecycle`, `view`)
- WorkManager `2.10.0`
- **Media3 ExoPlayer `1.5.1`** (`androidx.media3:media3-exoplayer`)
- JUnit `4.13.2`

**Manifest Permissions (`AndroidManifest.xml`):**
- `CAMERA` (Ghost Camera progress photos; optional hardware feature)
- `INTERNET` & `ACCESS_NETWORK_STATE` (24/7 live radio & World Radio Roulette)
- `VIBRATE` (haptic cues)
- `POST_NOTIFICATIONS` (Android 13+ timers, radio controls & funny reminders)
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` (`RestTimerService`), `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (`MusicStreamService`)
- `WAKE_LOCK` (continuous audio streaming with screen locked)

---

## 14. Build, ProGuard/R8, Tests & Verification

- **Build command:**
  ```powershell
  ./gradlew testDebugUnitTest assembleRelease
  ```
- **R8 / ProGuard (`app/proguard-rules.pro`):** Keeps `kotlinx.serialization` serializers for both `com.attan.forge.data.model.**` (export/patch models) and `com.attan.forge.core.util.**` (`WorldRadioRating`). Media3 ships its own consumer ProGuard rules.
- **Unit Tests (`ForgeEngineTest.kt`):** Covers exact Google Sheet structure (Day 1 warmups, Day 4 arm priority, Day 5 both orderings, all exercise IDs mapped), date/photo/cardio progression math, plate calculator (`47.5 kg` → `10 + 2.5 + 1.25 kg` per side), gap-tolerant 7-day rolling average, JSON export & patch round-trip, and CSV escaping.
- **Pixel 4 Hardware Verification Summary:**
  - Verified all 8 Workout Radio stations (incl. **Phonk Nation**, **Workout Rock**, **Beat Blender**, **Afrobeat N1**, **Rahbaniyat**, **Hotmix Rap FR**, **Japan Hits**) streaming `state=3 (PLAYING)` with cleaned ICY track metadata and zero crashes.
  - Verified World Radio Roulette live failover in real time (failed initial country → automatically queued in `missedQueue` → played **Morocco** with `actions=2` no-skip notification & `actions=519` `MediaSession`).
  - Visually verified `AMOLED` and waving Morocco `Flag` themes on `1080×2280 @ 440 dpi`, compact `Today` layout (CTA clears bottom pill bar even with rating bar expanded), `Plan > 6-Day Split` (no Day 5 toggle), `Plan > Animations` (single-line search + count), `Log`, `Stats`, `Photo Studio` (`0/6 TODAY` badge), and `Live Workout`.

---

## 15. Known Notes & Troubleshooting

- **Basement / zero-signal gyms:** Live radio uses ~57 MB/hr (~29 MB/hr on SomaFM with Data Saver). Drop any long `.mp3`/`.m4a`/`.flac` mixes into `Android/data/com.attan.forge/files/workout_music/` and select **Local Mixes** in Settings for 0 MB offline playback.
- **Commercial / community radio:** Only **Phonk Nation**, **Beat Blender**, and **Groove Salad** are marked `AD-FREE`. Commercial stations (`Workout Rock`, global/World Radio stations) may play occasional station IDs or brief ads.
- **World Radio station occasionally down:** Expected for live global internet radio; FORGE automatically queues unavailable stations for retry next session/day and moves immediately to the next country.
- **Day 5 Push Order:** Toggle removed from UI. Fresh installs default to `Bench First → OH Tricep 2nd → Incline DB → OHP`; devices with `day5OhpFirst = true` already saved keep `OHP First → OH Tricep 2nd → Bench` unless changed via a `forge_plan_override.json` patch or app reset.
- **Uninstall behavior:** Uninstalling FORGE permanently deletes the Room database, 7-day Recovery Vault, app-external `progress_photos/`, `workout_music/`, and `agent_export/` mirror. Always run `sync_and_clean_forge.ps1` (or back up `/sdcard/Documents/ForgeWorkout/`) before uninstalling.
- **Gradle comma-in-path issue:** Keep `ksp.useKSP2=true` in `gradle.properties` and `exportSchema = false` in `ForgeDatabase.kt` on Windows paths containing commas.

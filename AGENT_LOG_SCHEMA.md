# FORGE — Agent-Readable Log Schema (`v1.0`)

Whenever you log a workout, set, daily check-in, weekly measurement, or progress photo inside **FORGE**, the app automatically writes deterministic, UTF-8 files to:

- Primary (public, no root, USB/MTP/adb readable): `/sdcard/Documents/ForgeWorkout/`
- Mirror (app-specific external dir): `/sdcard/Android/data/com.attan.forge/files/agent_export/`

Pull them in one command from this repo:
```powershell
.\scripts\pull_forge_logs.ps1
```

## Files Written

| File | Purpose |
|---|---|
| `FORGE_SUMMARY.md` | Human & LLM-ready briefing: KPIs, 7-day avg, last 7 sessions set-by-set, progression upgrades ready, elbow/soreness trend, missed/partial days & triggers. Read this first! |
| `forge_state.json` | Complete machine-readable state (`schema_version: "1.0"`): settings, plan snapshot, workouts + sets, daily logs, weekly measurements, photo metadata, achievements, progression alerts. |
| `forge_daily_log.csv` | Exact 1:1 mirror of the original Google Sheet `Daily Log` tab columns (pasteable/importable directly). |
| `forge_sets.csv` | Flat tidy CSV of every logged set (`session_id,date,plan_day,exercise_id,exercise_name,set_index,set_type,weight_kg,reps,duration_sec,rir,completed,variation,rest_actual_sec,note`). |
| `forge_measurements.csv` | Weekly cold, unpumped morning measurements matching Section 2 (`date,milestone,waist_cm,upper_arm_r_cm,upper_arm_l_cm,forearm_r_cm,forearm_l_cm,chest_cm,thigh_r_cm,notes`). |
| `world_radio_ratings.csv` | Daily World Radio Roulette 1–5★ country ratings (`date,country_code,country,station_name,rating_1_to_5,note`). |
| `AGENT_README.md` | Self-contained guide written next to the exported files so any agent (Antigravity, Claude Code, Codex, ChatGPT, Gemini) understands the schema immediately. |

## Enum Conventions
- `workout_done`: `"Y" | "Partial" | "Rest" | "Missed" | ""` (matches Google Sheet dropdown exactly!)
- `set_type`: `"WARMUP" | "WORKING"`
- `units`: Weight in `kg`, body measurements in `cm`, sleep in `hrs`, energy/soreness/elbow scores `1..10` (`10` = best/fresh/pain-free elbow).
- **Important rule**: Elbow score `<= 5` flags tendon-caution mode on forearm/arm-wrestling exercises (`wrist_curl`, `strap_pronation`, `reverse_ez_curl`).

## Two-Way Plan Updates
Agents can also generate a `forge_plan_override.json` (matching `PlanOverridePayload` in `AgentExportModels.kt`) to adjust target weights, rep ranges, Day 5 order, or notes; the app repository supports importing it via `importAgentPlanOverride()`.

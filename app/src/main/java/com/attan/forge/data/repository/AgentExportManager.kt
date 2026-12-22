package com.attan.forge.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.model.AgentExportSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportResult(
    val success: Boolean,
    val publicFolderPath: String,
    val appMirrorFolderPath: String,
    val filesWritten: List<String>,
    val exportedAtIso: String,
    val error: String? = null,
)

class AgentExportManager(private val context: Context) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val publicRelativeDir = "${Environment.DIRECTORY_DOCUMENTS}/ForgeWorkout"
    private val mirrorDir: File
        get() = File(context.getExternalFilesDir(null), "agent_export").apply { mkdirs() }

    suspend fun exportSnapshot(snapshot: AgentExportSnapshot): ExportResult = withContext(Dispatchers.IO) {
        try {
            val filesContent = mapOf(
                "forge_state.json" to json.encodeToString(snapshot),
                "forge_daily_log.csv" to buildDailyLogCsv(snapshot),
                "forge_sets.csv" to buildSetsCsv(snapshot),
                "forge_measurements.csv" to buildMeasurementsCsv(snapshot),
                "world_radio_ratings.csv" to buildWorldRadioCsv(snapshot),
                "FORGE_SUMMARY.md" to buildSummaryMarkdown(snapshot),
                "AGENT_README.md" to buildAgentReadme(snapshot),
            )

            val writtenNames = mutableListOf<String>()
            val mirror = mirrorDir

            // 1. Always write to app-external mirror (guaranteed no permission issues)
            for ((name, content) in filesContent) {
                val file = File(mirror, name)
                val tmp = File(mirror, ".$name.tmp")
                tmp.writeText(content, Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    file.writeText(content, Charsets.UTF_8)
                    tmp.delete()
                }
                writtenNames.add(name)
            }

            // 2. Also write to public /sdcard/Documents/ForgeWorkout/ via MediaStore (Android 10+)
            //    so adb pull, USB MTP, Termux, Antigravity, Claude Code, Codex can read with zero root!
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                for ((name, content) in filesContent) {
                    writeToPublicDocuments(name, mimeTypeFor(name), content.toByteArray(Charsets.UTF_8))
                }
            } else {
                @Suppress("DEPRECATION")
                val pub = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "ForgeWorkout")
                pub.mkdirs()
                for ((name, content) in filesContent) {
                    File(pub, name).writeText(content, Charsets.UTF_8)
                }
            }

            ExportResult(
                success = true,
                publicFolderPath = "/sdcard/Documents/ForgeWorkout",
                appMirrorFolderPath = mirror.absolutePath,
                filesWritten = writtenNames,
                exportedAtIso = snapshot.exportedAtIso,
            )
        } catch (t: Throwable) {
            ExportResult(
                success = false,
                publicFolderPath = "/sdcard/Documents/ForgeWorkout",
                appMirrorFolderPath = mirrorDir.absolutePath,
                filesWritten = emptyList(),
                exportedAtIso = snapshot.exportedAtIso,
                error = t.message ?: t::class.java.simpleName,
            )
        }
    }

    suspend fun buildSummaryText(snapshot: AgentExportSnapshot): String = withContext(Dispatchers.Default) {
        buildSummaryMarkdown(snapshot)
    }

    suspend fun buildShareZipUri(snapshot: AgentExportSnapshot, includePhotos: Boolean = false): Uri =
        withContext(Dispatchers.IO) {
            val shareDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val zipFile = File(shareDir, "forge_logs_${snapshot.exportedAtIso.take(10)}.zip")
            val filesContent = mapOf(
                "forge_state.json" to json.encodeToString(snapshot),
                "forge_daily_log.csv" to buildDailyLogCsv(snapshot),
                "forge_sets.csv" to buildSetsCsv(snapshot),
                "forge_measurements.csv" to buildMeasurementsCsv(snapshot),
                "world_radio_ratings.csv" to buildWorldRadioCsv(snapshot),
                "FORGE_SUMMARY.md" to buildSummaryMarkdown(snapshot),
                "AGENT_README.md" to buildAgentReadme(snapshot),
            )
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                for ((name, content) in filesContent) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                if (includePhotos) {
                    val photoDir = File(context.filesDir, "progress_photos")
                    if (photoDir.exists()) {
                        photoDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                            zos.putNextEntry(ZipEntry("progress_photos/${file.name}"))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        }

    private fun writeToPublicDocuments(fileName: String, mimeType: String, bytes: ByteArray) {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val relativePathWithSlash = "$publicRelativeDir/"

        val existingUri: Uri? = resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
            arrayOf(fileName, relativePathWithSlash),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(0)
                ContentUris.withAppendedId(collection, id)
            } else null
        }

        val targetUri: Uri? = if (existingUri != null) {
            existingUri
        } else {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePathWithSlash)
            }
            resolver.insert(collection, values)
        }

        if (targetUri != null) {
            try {
                resolver.openOutputStream(targetUri, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
            } catch (_: SecurityException) {
                // If an older app install owns the row, try recreating under a fresh MediaStore entry after best-effort delete
                runCatching { resolver.delete(targetUri, null, null) }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePathWithSlash)
                }
                resolver.insert(collection, values)?.let { fresh ->
                    resolver.openOutputStream(fresh, "wt")?.use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                }
            }
        }
    }

    private fun mimeTypeFor(fileName: String): String = when {
        fileName.endsWith(".json") -> "application/json"
        fileName.endsWith(".csv") -> "text/csv"
        fileName.endsWith(".md") -> "text/markdown"
        else -> "text/plain"
    }

    /**
     * Exact 1:1 columns matching the user's Google Sheet "Daily Log" tab!
     */
    private fun buildDailyLogCsv(snapshot: AgentExportSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "Date", "Day", "Plan Day", "Morning Weight (kg)", "7-Day Rolling Avg (kg)",
                "Sleep (hrs)", "Calories (kcal)", "Protein (g)", "Steps", "Workout Done?",
                "Cardio Done (min & HR/RPE)", "Key Lifts / Arm & Forearm Notes",
                "Energy / Soreness / Elbow Check (1-10)", "Photo Check-In", "Daily Triggers / Context"
            ).joinToString(",") { FormatUtils.csvEscape(it) }
        )
        for (row in snapshot.dailyLogs) {
            val compositeScore = listOfNotNull(
                row.energyScore?.let { "E:$it" },
                row.sorenessScore?.let { "S:$it" },
                row.elbowScore?.let { "Elbow:$it" },
            ).joinToString(" | ")
            val triggersAndNotes = listOfNotNull(
                row.dailyTriggers.takeIf { it.isNotEmpty() }?.joinToString("; "),
                row.freeNotes.takeIf { it.isNotBlank() },
            ).joinToString(" — ")
            sb.appendLine(
                listOf(
                    row.date,
                    row.weekday,
                    row.planDayLabel,
                    row.morningWeightKg?.let { FormatUtils.formatWeight(it) } ?: "",
                    row.rolling7DayAvgKg?.let { String.format(java.util.Locale.ENGLISH, "%.2f", it) } ?: "",
                    row.sleepHrs?.let { FormatUtils.formatWeight(it) } ?: "",
                    row.caloriesKcal?.toString() ?: "",
                    row.proteinG?.toString() ?: "",
                    row.steps?.toString() ?: "",
                    row.workoutDone,
                    row.cardioDoneSummary,
                    row.keyLiftsNotes,
                    compositeScore,
                    row.photoCheckIn,
                    triggersAndNotes,
                ).joinToString(",") { FormatUtils.csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun buildSetsCsv(snapshot: AgentExportSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine(
            "session_id,date,plan_day,slot_key,exercise_id,exercise_name,set_index,set_type,weight_kg,reps,duration_sec,rir,completed,is_pr,variation,rest_actual_sec,note"
        )
        for (session in snapshot.workoutSessions.sortedBy { it.startedAtMs }) {
            for (set in session.sets) {
                sb.appendLine(
                    listOf(
                        session.sessionId.toString(),
                        session.date,
                        session.planDayTitle,
                        set.slotKey,
                        set.exerciseId,
                        set.exerciseName,
                        set.setIndex.toString(),
                        set.setType,
                        set.weightKg?.let { FormatUtils.formatWeight(it) } ?: "",
                        set.reps?.toString() ?: "",
                        set.durationSec?.toString() ?: "",
                        set.rir?.toString() ?: "",
                        set.completed.toString(),
                        set.isPr.toString(),
                        set.variation,
                        set.restActualSec?.toString() ?: "",
                        set.note,
                    ).joinToString(",") { FormatUtils.csvEscape(it) }
                )
            }
        }
        return sb.toString()
    }

    private fun buildMeasurementsCsv(snapshot: AgentExportSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("date,milestone,waist_cm,upper_arm_r_cm,upper_arm_l_cm,forearm_r_cm,forearm_l_cm,chest_cm,thigh_r_cm,notes")
        for (m in snapshot.weeklyMeasurements) {
            sb.appendLine(
                listOf(
                    m.date,
                    m.milestone,
                    m.waistCm?.toString() ?: "",
                    m.upperArmRightCm?.toString() ?: "",
                    m.upperArmLeftCm?.toString() ?: "",
                    m.forearmRightCm?.toString() ?: "",
                    m.forearmLeftCm?.toString() ?: "",
                    m.chestCm?.toString() ?: "",
                    m.thighRightCm?.toString() ?: "",
                    m.notes,
                ).joinToString(",") { FormatUtils.csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun buildWorldRadioCsv(snapshot: AgentExportSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("date,country_code,country,station_name,rating_1_to_5,note")
        for (r in snapshot.worldRadioRatings) {
            sb.appendLine(
                listOf(r.date, r.cc, r.country, r.stationName, r.rating.toString(), r.note)
                    .joinToString(",") { FormatUtils.csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun buildSummaryMarkdown(snapshot: AgentExportSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("# FORGE Workout & Body Recomposition Summary")
        sb.appendLine("_Exported: ${snapshot.exportedAtIso} · Schema v${snapshot.schemaVersion}_")
        sb.appendLine()
        sb.appendLine("## Plan Context")
        sb.appendLine("- **Plan Start:** ${snapshot.plan.planStartDate} (Current Week **${snapshot.plan.currentWeekNumber}**)")
        sb.appendLine("- **Cardio Phase:** ${snapshot.plan.currentCardioPhase}")
        sb.appendLine("- **Day 5 Order:** ${if (snapshot.plan.day5OhpFirst) "OHP First → OH Tricep → Bench" else "Bench First → OH Tricep → Incline DB"}")
        sb.appendLine("- **Rank / Streak:** Level ${snapshot.profileAndGamification.level} (${snapshot.profileAndGamification.rankTitle}) · ${snapshot.profileAndGamification.totalXp} XP · Streak: ${snapshot.profileAndGamification.currentStreakDays} days")
        sb.appendLine("- **Elbow Health Status:** **${snapshot.elbowHealthFlag}**")
        sb.appendLine()
        sb.appendLine("## Key Metrics (KPIs)")
        val k = snapshot.kpis
        sb.appendLine("- Weight: start `${FormatUtils.formatWeightKg(k.startingWeightKg)}` → latest `${FormatUtils.formatWeightKg(k.latestWeightKg)}` (7-day avg `${FormatUtils.formatWeightKg(k.latest7DayAvgWeightKg)}`, delta `${FormatUtils.formatSigned(k.totalWeightChangeKg, " kg")}`)")
        sb.appendLine("- Measurements change: Waist `${FormatUtils.formatSigned(k.waistChangeCm, " cm")}` · Upper Arm `${FormatUtils.formatSigned(k.upperArmAvgChangeCm, " cm")}` · Forearm `${FormatUtils.formatSigned(k.forearmAvgChangeCm, " cm")}`")
        sb.appendLine("- Daily Averages: Calories `${k.avgDailyCalories?.toInt() ?: "—"} kcal` · Protein `${k.avgDailyProteinG?.toInt() ?: "—"} g` · Sleep `${k.avgSleepHrs?.let { String.format(java.util.Locale.ENGLISH, "%.1f", it) } ?: "—"} hrs` · Steps `${k.avgDailySteps?.toInt() ?: "—"}`")
        sb.appendLine("- Readiness Averages (1–10): Energy `${k.avgEnergy?.let { String.format(java.util.Locale.ENGLISH, "%.1f", it) } ?: "—"}` · Soreness `${k.avgSoreness?.let { String.format(java.util.Locale.ENGLISH, "%.1f", it) } ?: "—"}` · Elbow `${k.avgElbowScore?.let { String.format(java.util.Locale.ENGLISH, "%.1f", it) } ?: "—"}`")
        sb.appendLine("- Attendance: `${k.workoutsCompletedCount}` Done (`Y`) · `${k.workoutsPartialCount}` Partial · `${k.daysMissedCount}` Missed")
        sb.appendLine()
        if (snapshot.progressionAlerts.isNotEmpty()) {
            sb.appendLine("## Ready to Progress (Weight Upgrades)")
            for (alert in snapshot.progressionAlerts) {
                sb.appendLine("- **${alert.exerciseName}**: ${FormatUtils.formatWeightKg(alert.currentWeightKg)} → **${FormatUtils.formatWeightKg(alert.suggestedWeightKg)}** (${alert.reason}; last: ${alert.lastSetSummary})")
            }
            sb.appendLine()
        }
        if (snapshot.worldRadioRatings.isNotEmpty()) {
            sb.appendLine("## World Radio Country Ratings")
            for (r in snapshot.worldRadioRatings.take(15)) {
                sb.appendLine("- ${r.date} · **${r.country}** (${r.stationName}): **${r.rating}/5★**" + if (r.note.isNotBlank()) " — ${r.note}" else "")
            }
            sb.appendLine()
        }
        sb.appendLine("## Recent Workouts (last 7)")
        val recentSessions = snapshot.workoutSessions.take(7)
        if (recentSessions.isEmpty()) {
            sb.appendLine("_No workouts logged yet._")
        } else {
            for (s in recentSessions) {
                sb.appendLine("### ${s.date} — ${s.planDayTitle} [${s.status}, ${s.durationMinutes} min, ${FormatUtils.formatVolume(s.totalVolumeKg)}]")
                val byEx = s.sets.filter { it.completed }.groupBy { it.exerciseName }
                for ((exName, sets) in byEx) {
                    val setsStr = sets.joinToString(", ") { set ->
                        val tag = if (set.setType == "WARMUP") "WU " else ""
                        val wt = set.weightKg?.let { "${FormatUtils.formatWeight(it)}kg" } ?: "BW"
                        val amt = set.durationSec?.let { "${it}s" } ?: "${set.reps ?: 0}"
                        val rir = set.rir?.let { " @RIR$it" } ?: ""
                        "$tag$wt×$amt$rir"
                    }
                    sb.appendLine("- $exName: $setsStr")
                }
                if (s.cardio1Completed) {
                    sb.appendLine("- Cardio 1: ${s.cardio1Type} (${s.cardio1Minutes} min ${s.cardio1AvgHrOrRpe})")
                }
                if (s.cardio2Completed) {
                    sb.appendLine("- Cardio 2 Finisher: ${s.cardio2Minutes} min")
                }
                if (s.notes.isNotBlank()) sb.appendLine("- Notes: ${s.notes}")
            }
        }
        sb.appendLine()
        sb.appendLine("## Recent Daily Logs (active / logged days)")
        val todayStr = java.time.LocalDate.now().toString()
        val relevantLogs = snapshot.dailyLogs.filter { d ->
            d.date <= todayStr || d.morningWeightKg != null || d.caloriesKcal != null || d.workoutDone.isNotBlank()
        }.takeLast(14)
        if (relevantLogs.isEmpty()) {
            sb.appendLine("_Plan starts ${snapshot.plan.planStartDate}. No daily check-ins logged yet._")
        } else {
            for (d in relevantLogs) {
                val triggers = if (d.dailyTriggers.isNotEmpty()) " [Triggers: ${d.dailyTriggers.joinToString(", ")}]" else ""
                val score = listOfNotNull(
                    d.energyScore?.let { "E:$it" },
                    d.sorenessScore?.let { "S:$it" },
                    d.elbowScore?.let { "Elb:$it" },
                ).joinToString("/")
                sb.appendLine("- `${d.date}` (${d.weekday}) ${d.planDayLabel}: Wt `${d.morningWeightKg?.let { FormatUtils.formatWeight(it) } ?: "—"}kg` (7d `${d.rolling7DayAvgKg?.let { String.format(java.util.Locale.ENGLISH, "%.1f", it) } ?: "—"}`), Sleep `${d.sleepHrs ?: "—"}h`, Kcal `${d.caloriesKcal ?: "—"}`, Prot `${d.proteinG ?: "—"}g`, Steps `${d.steps ?: "—"}`, Gym `${d.workoutDone.ifBlank { "—" }}`, Scores `$score`$triggers")
            }
        }
        return sb.toString()
    }

    private fun buildAgentReadme(snapshot: AgentExportSnapshot): String = """
        # FORGE Agent Export Bundle (Schema v${snapshot.schemaVersion})

        This folder is auto-updated every time Attan saves a workout, set, daily check-in, weekly measurement, or progress photo in the **FORGE** Android app.

        ## Reading order for AI agents (Antigravity / Claude Code / Codex / Gemini / ChatGPT)
        1. `FORGE_SUMMARY.md` — Concise briefing of KPIs, progression alerts, recent workouts, and elbow/tendon readiness.
        2. `forge_state.json` — Complete structured JSON snapshot (`schemaVersion = "${snapshot.schemaVersion}"`).
        3. `forge_sets.csv` — Flat set-by-set table for Python/pandas/SQL trend analysis.
        4. `forge_daily_log.csv` — Exact 1:1 mirror of the original Google Sheet `Daily Log` tab.
        5. `forge_measurements.csv` — Weekly cold, unpumped measurements (`cm`).

        ## Important Conventions
        - Units: weights in `kg`, measurements in `cm`, sleep in `hrs`, scores in `1..10` (`10` = best energy / least sore / pain-free elbow).
        - `workoutDone`: `"Y" | "Partial" | "Rest" | "Missed" | ""`
        - Elbow check `<= 5`: Tendon caution flag — prioritize 2–3 RIR on Wrist Curls, Strap Pronation, Reverse EZ Curls.
        - Arm Priority Days: Day 4 (Biceps & Hammers first while fresh) & Day 5 (Heavy press → OH Tricep Ext 2nd).
        - To send updated target weights or settings back to the phone, generate a `forge_plan_override.json` with keys:
          `schemaVersion`, `noteFromAgent`, `day5OhpFirst`, `targetCaloriesKcal`, `targetProteinG`, `targetSteps`, `exerciseUpdates: [{ exerciseId, customWeightKg, preferredVariation, customNote }]`.
          The user can import it inside **FORGE → AI / Settings → Import Plan Patch**.
    """.trimIndent()
}

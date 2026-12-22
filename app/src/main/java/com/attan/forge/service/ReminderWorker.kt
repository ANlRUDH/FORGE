package com.attan.forge.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.attan.forge.MainActivity
import com.attan.forge.R
import com.attan.forge.core.util.CoachQuotes
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.db.ForgeDatabase
import com.attan.forge.data.repository.ForgeRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Checks every ~2.5 hours for unfilled items today and sends a single funny, non-spammy nudge!
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = ForgeRepository(applicationContext)
        val prefs = repo.preferencesFlow.first()
        if (!prefs.remindersEnabled) return Result.success()

        val now = LocalTime.now()
        if (now.hour < 7 || now.hour >= 22) return Result.success()

        val today = LocalDate.now()
        val todayStr = today.toString()
        val startDate = FormatUtils.parseDate(prefs.planStartDate)
        val dao = ForgeDatabase.getInstance(applicationContext).forgeDao()
        val log = dao.getDailyLog(todayStr)
        val photosToday = dao.getAllPhotosAsc().count { it.date == todayStr }
        val measureToday = dao.getAllMeasurementsAsc().any { it.date == todayStr }
        val isBeforeStart = today.isBefore(startDate)
        val isRestDay = !isBeforeStart && FormatUtils.planDayNumberForDate(today, startDate) == 7
        val photoDue = isBeforeStart || FormatUtils.isPhotoDueDate(today, startDate)
        val measureDue = FormatUtils.isMeasurementDueDate(today, startDate)

        val sentPrefs = applicationContext.getSharedPreferences("forge_reminder_flags", Context.MODE_PRIVATE)
        fun alreadySent(key: String) = sentPrefs.getString(key, "") == todayStr
        fun markSent(key: String) = sentPrefs.edit().putString(key, todayStr).apply()

        var title: String? = null
        var body: String? = null
        var sentKey: String? = null

        when {
            // Baseline Day 0 or 3-Day Photo check-in
            photoDue && photosToday == 0 && now.hour >= 8 && !alreadySent("photo") -> {
                title = if (isBeforeStart) "Baseline Day 0 Photos!" else "Photo Check-In Due!"
                body = CoachQuotes.photoReminders.random()
                sentKey = "photo"
            }
            // Morning weight + sleep check-in
            !isBeforeStart && (log?.morningWeightKg == null || log.sleepHrs == null) && now.hour in 8..12 && !alreadySent("morning") -> {
                title = "Morning Weigh-In Calling"
                body = CoachQuotes.morningWeightReminders.random()
                sentKey = "morning"
            }
            // Weekly Wednesday measurements
            !isBeforeStart && measureDue && !measureToday && now.hour in 9..14 && !alreadySent("measure") -> {
                title = "Wednesday Tape Check!"
                body = CoachQuotes.measureReminders.random()
                sentKey = "measure"
            }
            // Workout check-in
            !isBeforeStart && !isRestDay && (log?.workoutDone.isNullOrBlank()) && now.hour in 17..20 && !alreadySent("workout") -> {
                title = "Iron Attendance Check"
                body = CoachQuotes.workoutReminders.random()
                sentKey = "workout"
            }
            // Evening macros & steps
            !isBeforeStart && (log?.caloriesKcal == null || log.proteinG == null || log.steps == null) && now.hour in 19..21 && !alreadySent("evening") -> {
                title = "Protein & Steps Check"
                body = CoachQuotes.eveningMacroReminders.random()
                sentKey = "evening"
            }
        }

        if (title != null && body != null && sentKey != null) {
            postNotification(title, body, sentKey.hashCode())
            markSent(sentKey)
        }
        return Result.success()
    }

    private fun postNotification(title: String, body: String, notifId: Int) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Funny Check-In Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Playful nudges when today's logs, photos, or workouts are still unfilled"
                }
            )
        }
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext, notifId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_dumbbell)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching { nm.notify(notifId, notif) }
    }

    companion object {
        private const val CHANNEL_ID = "forge_funny_reminders"
        private const val WORK_NAME = "forge_unfilled_log_reminder"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(150, TimeUnit.MINUTES)
                .setInitialDelay(45, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req,
            )
        }
    }
}

package com.attan.forge.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.attan.forge.MainActivity
import com.attan.forge.R
import com.attan.forge.core.util.FormatUtils

/**
 * Lightweight foreground notification displaying active rest or cardio interval countdown
 * even when the user locks their phone or switches to Spotify/music.
 */
class RestTimerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_UPDATE
        if (action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "FORGE Rest Timer"
        val remainingSec = intent?.getIntExtra(EXTRA_SECONDS, 0) ?: 0
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: ""

        ensureChannel()
        val notification = buildNotification(title, remainingSec, subtitle)
        runCatching { startForeground(NOTIF_ID, notification) }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.timer_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.timer_channel_desc)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(title: String, remainingSec: Int, subtitle: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_dumbbell)
            .setContentTitle("$title · ${FormatUtils.formatTimer(remainingSec)}")
            .setContentText(subtitle.ifBlank { "Tap to return to your workout" })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPending)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "forge_timer_channel"
        const val NOTIF_ID = 4201
        const val ACTION_UPDATE = "com.attan.forge.TIMER_UPDATE"
        const val ACTION_STOP = "com.attan.forge.TIMER_STOP"
        const val EXTRA_TITLE = "title"
        const val EXTRA_SECONDS = "seconds"
        const val EXTRA_SUBTITLE = "subtitle"

        fun update(context: Context, title: String, remainingSec: Int, subtitle: String = "") {
            val i = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SECONDS, remainingSec)
                putExtra(EXTRA_SUBTITLE, subtitle)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(i)
                } else {
                    context.startService(i)
                }
            }
        }

        fun stop(context: Context) {
            val i = Intent(context, RestTimerService::class.java).apply { action = ACTION_STOP }
            runCatching { context.startService(i) }
        }
    }
}

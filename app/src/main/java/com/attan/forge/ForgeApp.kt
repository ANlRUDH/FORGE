package com.attan.forge

import android.app.Application
import com.attan.forge.core.util.HapticManager
import com.attan.forge.core.util.SoundCueManager
import com.attan.forge.data.repository.ForgeRepository
import com.attan.forge.service.ReminderWorker

class ForgeApp : Application() {
    lateinit var repository: ForgeRepository
        private set
    lateinit var haptics: HapticManager
        private set
    lateinit var sounds: SoundCueManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ForgeRepository(this)
        haptics = HapticManager(this)
        sounds = SoundCueManager(this)
        // Purge any reset archives older than 7 days, refresh silent export, and schedule funny reminders
        repository.purgeExpiredArchivesAsync()
        repository.scheduleAutoExport()
        ReminderWorker.schedule(this)
    }
}

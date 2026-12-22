package com.attan.forge.core.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.attan.forge.R
import com.attan.forge.service.MusicStreamService
import kotlinx.coroutines.flow.StateFlow
import java.io.File

enum class MusicPlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR,
}

data class MusicState(
    val track: GymVibeTrack = GymVibeTrack.OFF,
    val status: MusicPlaybackStatus = MusicPlaybackStatus.IDLE,
    val nowPlaying: String = "",
    val errorMessage: String? = null,
    val volume: Float = 0.72f,
    val dataSaver: Boolean = false,
    val localFileCount: Int = 0,
    val activeBitrateLabel: String = "",
    val isWorldRadio: Boolean = false,
    val worldStation: WorldStation? = null,
)

/**
 * Verified live 24/7 continuous HTTPS gym radio stations (zero short loops!)
 * plus an offline local folder mode (`Android/data/com.attan.forge/files/workout_music/`)
 * for basement gyms with zero mobile signal.
 */
enum class GymVibeTrack(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val bitrateLabel: String,
    val dataSaverBitrateLabel: String? = null,
    val adFree: Boolean = false,
    val badgeLabel: String? = null,
    val streamUrls: List<String> = emptyList(),
    val dataSaverUrl: String? = null,
    val isOfflineFolder: Boolean = false,
) {
    OFF(
        label = "Mute",
        shortLabel = "Off",
        subtitle = "Keep background silent",
        bitrateLabel = "0 MB/hr",
    ),
    PHONK(
        label = "Phonk Nation",
        shortLabel = "Phonk",
        subtitle = "Heavy drift phonk & bass",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        adFree = true,
        badgeLabel = "AD-FREE",
        streamUrls = listOf(
            "https://radio.mxnticek.eu/listen/phonk/128.mp3",
            "https://stream.laut.fm/phonk",
        ),
    ),
    ROCK(
        label = "Workout Rock",
        shortLabel = "Rock",
        subtitle = "Gym rock & modern metal",
        bitrateLabel = "128k AAC · ~57 MB/hr",
        badgeLabel = "EN ROCK",
        streamUrls = listOf(
            "https://radio6.dixi.md/listen/workout_rock/workout.aac",
        ),
    ),
    CARDIO(
        label = "Beat Blender",
        shortLabel = "House",
        subtitle = "Deep house for cardio",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        dataSaverBitrateLabel = "64k AAC · ~29 MB/hr",
        adFree = true,
        badgeLabel = "AD-FREE",
        streamUrls = listOf(
            "https://ice1.somafm.com/beatblender-128-mp3",
            "https://ice2.somafm.com/beatblender-128-mp3",
            "https://ice4.somafm.com/beatblender-128-mp3",
        ),
        dataSaverUrl = "https://ice1.somafm.com/beatblender-64-aac",
    ),
    COOLDOWN(
        label = "Groove Salad",
        shortLabel = "Chill",
        subtitle = "Chill downtempo cooldown",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        adFree = true,
        badgeLabel = "AD-FREE",
        streamUrls = listOf(
            "https://ice1.somafm.com/groovesalad-128-mp3",
            "https://ice2.somafm.com/groovesalad-128-mp3",
        ),
    ),
    AFRICA(
        label = "Afrobeat N1",
        shortLabel = "Afro",
        subtitle = "Amapiano & Afrobeats (ZA)",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        badgeLabel = "AFRICA",
        streamUrls = listOf(
            "https://streamer.radio.co/s919e54210/listen",
            "https://live.afrionde.fr/afrionde8",
        ),
    ),
    ARABIC(
        label = "Rahbaniyat",
        shortLabel = "Arabic",
        subtitle = "90s Arabic pop & classics (LB)",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        badgeLabel = "ARABIC",
        streamUrls = listOf(
            "https://stream.zeno.fm/4g8xck48kfhvv",
            "https://stream.zeno.fm/9vrahqqfuuhvv",
        ),
    ),
    EUROPE(
        label = "Hotmix Rap FR",
        shortLabel = "FR Rap",
        subtitle = "French hip-hop & beats (FR)",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        badgeLabel = "EUROPE",
        streamUrls = listOf(
            "https://streaming.hotmixradio.com/hotmix-rap-fr-mp3?provider=radiobrowser",
            "https://live.kissfm.ro/kissfm.aacp",
        ),
    ),
    JAPAN(
        label = "Japan Hits",
        shortLabel = "J-Pop",
        subtitle = "Tokyo J-Pop & upbeat hits (JP)",
        bitrateLabel = "128k MP3 · ~57 MB/hr",
        badgeLabel = "JAPAN",
        streamUrls = listOf(
            "https://quincy.torontocast.com:2020/stream.mp3",
            "https://kpop.onlyhit.us/play",
        ),
    ),
    OFFLINE(
        label = "Local Mixes",
        shortLabel = "Local",
        subtitle = "Shuffle your own MP3/M4A/FLAC files offline",
        bitrateLabel = "0 MB/hr · Offline folder",
        adFree = true,
        isOfflineFolder = true,
    );

    fun urlsFor(dataSaver: Boolean): List<String> =
        if (dataSaver && !dataSaverUrl.isNullOrBlank()) {
            listOf(dataSaverUrl) + streamUrls
        } else {
            streamUrls
        }

    fun effectiveBitrateLabel(dataSaver: Boolean): String =
        if (dataSaver && !dataSaverBitrateLabel.isNullOrBlank()) dataSaverBitrateLabel else bitrateLabel
}

/**
 * Low-latency SoundPool SFX (set check, rest done, PR fanfare, cardio switch, shutter)
 * paired with [MusicStreamService] for continuous 24/7 non-repeating workout music.
 */
class SoundCueManager(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    var enabled: Boolean = true

    val musicState: StateFlow<MusicState> = MusicStreamService.state

    init {
        val savedVol = prefs.getFloat(KEY_VOLUME, 0.72f).coerceIn(0f, 1f)
        val savedSaver = prefs.getBoolean(KEY_DATA_SAVER, false)
        ensureOfflineFolder()
        WorldRadioManager.ensureInitialized(context)
        MusicStreamService.bootstrapDefaults(
            volume = savedVol,
            dataSaver = savedSaver,
            localFileCount = findOfflineAudioFiles(context).size,
        )
    }

    private val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(audioAttrs)
        .build()

    private val idSetCheck = pool.load(context, R.raw.sfx_set_check, 1)
    private val idTick = pool.load(context, R.raw.sfx_countdown_tick, 1)
    private val idRestDone = pool.load(context, R.raw.sfx_rest_done, 1)
    private val idPhaseSwitch = pool.load(context, R.raw.sfx_cardio_switch, 1)
    private val idPrFanfare = pool.load(context, R.raw.sfx_pr_fanfare, 1)
    private val idWorkoutDone = pool.load(context, R.raw.sfx_workout_complete, 1)
    private val idShutter = pool.load(context, R.raw.sfx_photo_shutter, 1)

    fun setCheck() = playSfx(idSetCheck, 0.72f)
    fun beepTick() = playSfx(idTick, 0.65f)
    fun restDone() = playSfx(idRestDone, 0.90f)
    fun phaseSwitch() = playSfx(idPhaseSwitch, 0.90f)
    fun prFanfare() = playSfx(idPrFanfare, 0.95f)
    fun workoutComplete() = playSfx(idWorkoutDone, 0.95f)
    fun shutter() = playSfx(idShutter, 0.80f)

    private fun playSfx(soundId: Int, vol: Float) {
        if (!enabled || soundId == 0) return
        runCatching { pool.play(soundId, vol, vol, 1, 0, 1f) }
    }

    fun setVibeTrack(track: GymVibeTrack) {
        refreshLocalFileCount()
        if (track == GymVibeTrack.OFF) {
            MusicStreamService.stop(context)
        } else {
            MusicStreamService.playStation(context, track)
        }
    }

    fun togglePlayPause() {
        MusicStreamService.togglePlayPause(context)
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_VOLUME, clamped).apply()
        MusicStreamService.setVolume(context, clamped)
    }

    fun setDataSaver(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
        MusicStreamService.setDataSaver(context, enabled)
    }

    fun refreshLocalFileCount(): Int {
        val count = findOfflineAudioFiles(context).size
        MusicStreamService.updateLocalFileCount(count)
        return count
    }

    fun stopMusic() {
        MusicStreamService.stop(context)
    }

    fun playWorldRadio() {
        WorldRadioManager.ensureInitialized(context)
        WorldRadioManager.resetAttemptBudget()
        val st = WorldRadioManager.uiState.value.todayStation
        MusicStreamService.playWorldStation(context, st)
    }

    private fun ensureOfflineFolder() {
        runCatching {
            val dir = offlineMusicDir(context)
            if (!dir.exists()) dir.mkdirs()
            val readme = File(dir, "README.txt")
            if (!readme.exists()) {
                readme.writeText(
                    "Drop any .mp3, .m4a, .aac, .ogg, .flac, or .wav mixes into this folder.\n" +
                        "Select 'Local Mixes' inside FORGE Settings & Audio to shuffle them completely offline.\n" +
                        "Note: uninstalling FORGE removes files inside Android/data/com.attan.forge/.\n"
                )
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "forge_music_prefs"
        private const val KEY_VOLUME = "music_volume"
        private const val KEY_DATA_SAVER = "music_data_saver"

        private val AUDIO_EXTS = setOf("mp3", "m4a", "aac", "ogg", "flac", "wav", "opus")

        fun offlineMusicDir(context: Context): File =
            File(context.getExternalFilesDir(null) ?: context.filesDir, "workout_music")

        fun findOfflineAudioFiles(context: Context): List<File> {
            val appDir = offlineMusicDir(context)
            val result = mutableListOf<File>()
            if (appDir.exists()) {
                appDir.walkTopDown()
                    .filter { it.isFile && it.extension.lowercase() in AUDIO_EXTS && it.length() > 16_384L }
                    .forEach { result.add(it) }
            }
            return result.sortedBy { it.name.lowercase() }
        }
    }
}

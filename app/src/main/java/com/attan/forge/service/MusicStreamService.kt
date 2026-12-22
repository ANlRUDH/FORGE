package com.attan.forge.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata as Media3Metadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.metadata.icy.IcyInfo
import com.attan.forge.MainActivity
import com.attan.forge.R
import com.attan.forge.core.util.GymVibeTrack
import com.attan.forge.core.util.MusicPlaybackStatus
import com.attan.forge.core.util.MusicState
import com.attan.forge.core.util.SoundCueManager
import com.attan.forge.core.util.WorldRadioCatalog
import com.attan.forge.core.util.WorldRadioManager
import com.attan.forge.core.util.WorldStation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Foreground MediaPlayback Service powered by Media3 ExoPlayer.
 * Streams continuous 24/7 ad-free HTTPS workout radio (with live ICY track titles,
 * backup relay failover, auto-reconnect, WakeLock+WifiLock, Bluetooth MediaSession controls,
 * and automatic pause when headphones unplug) or shuffles offline mixes from `workout_music/`.
 */
@OptIn(UnstableApi::class)
class MusicStreamService : Service() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentTrack: GymVibeTrack = GymVibeTrack.OFF
    private var currentWorldStation: WorldStation? = null
    private var candidateUrls: List<String> = emptyList()
    private var urlIndex: Int = 0
    private var retryCount: Int = 0
    private var reconnectRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        initMediaSession()
        initPlayer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_STATION -> {
                val trackName = intent.getStringExtra(EXTRA_TRACK)
                val target = GymVibeTrack.entries.firstOrNull { it.name == trackName } ?: GymVibeTrack.OFF
                if (target == GymVibeTrack.OFF) {
                    stopPlaybackAndSelf()
                } else {
                    startTrack(target)
                }
            }
            ACTION_PLAY_WORLD -> {
                val cc = intent.getStringExtra(EXTRA_WORLD_CC)
                val ws = WorldRadioCatalog.byCountryCode(cc) ?: WorldRadioManager.uiState.value.todayStation
                startWorldStation(ws)
            }
            ACTION_TOGGLE -> {
                val p = player
                if (currentWorldStation == null && currentTrack == GymVibeTrack.OFF) {
                    startTrack(GymVibeTrack.PHONK)
                } else if (p != null && (p.isPlaying || _state.value.status == MusicPlaybackStatus.BUFFERING)) {
                    p.pause()
                    _state.update { it.copy(status = MusicPlaybackStatus.PAUSED, errorMessage = null) }
                    updateNotification(ongoing = false)
                    updateMediaSession()
                } else if (_state.value.status == MusicPlaybackStatus.ERROR) {
                    val ws = currentWorldStation
                    if (ws != null) startWorldStation(ws) else startTrack(currentTrack)
                } else {
                    p?.play()
                    _state.update {
                        it.copy(
                            status = if (p?.playbackState == Player.STATE_READY) MusicPlaybackStatus.PLAYING else MusicPlaybackStatus.BUFFERING,
                            errorMessage = null,
                        )
                    }
                    startInForeground()
                    updateMediaSession()
                }
            }
            ACTION_NEXT -> if (currentWorldStation == null) cycleStation(step = 1)
            ACTION_PREV -> if (currentWorldStation == null) cycleStation(step = -1)
            ACTION_SET_VOLUME -> {
                val vol = intent.getFloatExtra(EXTRA_VOLUME, _state.value.volume).coerceIn(0f, 1f)
                player?.volume = vol
                _state.update { it.copy(volume = vol) }
            }
            ACTION_SET_DATA_SAVER -> {
                val saver = intent.getBooleanExtra(EXTRA_DATA_SAVER, false)
                _state.update {
                    it.copy(
                        dataSaver = saver,
                        activeBitrateLabel = if (it.track == GymVibeTrack.OFF) "" else it.track.effectiveBitrateLabel(saver),
                    )
                }
                if (currentTrack != GymVibeTrack.OFF && !currentTrack.isOfflineFolder &&
                    currentTrack.dataSaverUrl != null
                ) {
                    startTrack(currentTrack)
                }
            }
            ACTION_STOP, null -> {
                stopPlaybackAndSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun initMediaSession() {
        mediaSession = MediaSession(this, "ForgeWorkoutMusic").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (currentWorldStation != null || currentTrack != GymVibeTrack.OFF) {
                        player?.play()
                        startInForeground()
                    }
                }
                override fun onPause() {
                    player?.pause()
                }
                override fun onSkipToNext() {
                    // Strictly NO skipping World Radio mid-session!
                    if (currentWorldStation == null) cycleStation(step = 1)
                }
                override fun onSkipToPrevious() {
                    if (currentWorldStation == null) cycleStation(step = -1)
                }
                override fun onStop() {
                    stopPlaybackAndSelf()
                }
            })
            isActive = true
        }
    }

    private fun initPlayer() {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("FORGE-Workout/2.1")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            )
            .build()

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                volume = _state.value.volume
                addListener(playerListener)
            }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (currentWorldStation == null && currentTrack == GymVibeTrack.OFF) return
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update { it.copy(status = MusicPlaybackStatus.BUFFERING, errorMessage = null) }
                }
                Player.STATE_READY -> {
                    retryCount = 0
                    currentWorldStation?.let { ws ->
                        WorldRadioManager.onStationSucceeded(this@MusicStreamService, ws.cc)
                    }
                    val playing = player?.playWhenReady == true
                    _state.update {
                        it.copy(
                            status = if (playing) MusicPlaybackStatus.PLAYING else MusicPlaybackStatus.PAUSED,
                            errorMessage = null,
                        )
                    }
                }
                Player.STATE_ENDED -> {
                    if (currentWorldStation != null || !currentTrack.isOfflineFolder) {
                        scheduleReconnect(delayMs = 1500L)
                    }
                }
                Player.STATE_IDLE -> Unit
            }
            updateNotification(ongoing = _state.value.status == MusicPlaybackStatus.PLAYING || _state.value.status == MusicPlaybackStatus.BUFFERING)
            updateMediaSession()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (currentWorldStation == null && currentTrack == GymVibeTrack.OFF) return
            if (isPlaying) {
                _state.update { it.copy(status = MusicPlaybackStatus.PLAYING, errorMessage = null) }
            } else if (player?.playbackState == Player.STATE_READY) {
                _state.update { it.copy(status = MusicPlaybackStatus.PAUSED) }
            }
            updateNotification(ongoing = isPlaying || _state.value.status == MusicPlaybackStatus.BUFFERING)
            updateMediaSession()
        }

        override fun onMetadata(metadata: Metadata) {
            for (i in 0 until metadata.length()) {
                val entry = metadata.get(i)
                if (entry is IcyInfo && !entry.title.isNullOrBlank()) {
                    val clean = entry.title!!
                        .substringBefore("||")
                        .trim()
                        .removeSuffix("-")
                        .trim()
                    if (clean.isNotBlank() && clean != _state.value.nowPlaying) {
                        _state.update { it.copy(nowPlaying = clean) }
                        updateNotification(ongoing = _state.value.status == MusicPlaybackStatus.PLAYING || _state.value.status == MusicPlaybackStatus.BUFFERING)
                        updateMediaSession()
                    }
                }
            }
        }

        override fun onMediaMetadataChanged(mediaMetadata: Media3Metadata) {
            if (currentTrack.isOfflineFolder) {
                val title = mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
                val artist = mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
                val label = listOfNotNull(artist, title).joinToString(" – ")
                if (label.isNotBlank()) {
                    _state.update { it.copy(nowPlaying = label) }
                    updateNotification(ongoing = _state.value.status == MusicPlaybackStatus.PLAYING)
                    updateMediaSession()
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val ws = currentWorldStation
            if (ws != null) {
                Log.w(TAG, "World station error on ${ws.country} (${ws.stationName}): ${error.errorCodeName}")
                // Queue unavailable station & immediately auto-advance to next country!
                val fallback = WorldRadioManager.onStationFailed(this@MusicStreamService, ws.cc)
                if (fallback != null) {
                    startWorldStation(fallback)
                } else {
                    _state.update {
                        it.copy(
                            status = MusicPlaybackStatus.ERROR,
                            errorMessage = "${ws.country} unavailable — queued for next session",
                        )
                    }
                    updateNotification(ongoing = false)
                    updateMediaSession()
                }
                return
            }
            Log.w(TAG, "Stream error on ${currentTrack.label} [${urlIndex}]: ${error.errorCodeName} ${error.message}")
            if (currentTrack.isOfflineFolder) {
                _state.update {
                    it.copy(
                        status = MusicPlaybackStatus.ERROR,
                        errorMessage = "Could not play local audio file",
                    )
                }
                updateNotification(ongoing = false)
                updateMediaSession()
                return
            }

            // Try backup relay immediately before exponential retry backoff
            if (urlIndex + 1 < candidateUrls.size) {
                urlIndex += 1
                _state.update { it.copy(status = MusicPlaybackStatus.BUFFERING, errorMessage = "Switching relay…") }
                prepareCurrentUrl()
                return
            }
            if (retryCount < MAX_RETRIES) {
                retryCount += 1
                urlIndex = 0
                val waitMs = (2000L * (1 shl (retryCount - 1))).coerceAtMost(8000L)
                _state.update {
                    it.copy(
                        status = MusicPlaybackStatus.BUFFERING,
                        errorMessage = "Reconnecting ($retryCount/$MAX_RETRIES)…",
                    )
                }
                updateNotification(ongoing = true)
                scheduleReconnect(waitMs)
            } else {
                _state.update {
                    it.copy(
                        status = MusicPlaybackStatus.ERROR,
                        errorMessage = "Stream offline or no internet — tap to retry",
                    )
                }
                updateNotification(ongoing = false)
                updateMediaSession()
            }
        }
    }

    private fun startWorldStation(ws: WorldStation) {
        cancelReconnect()
        currentTrack = GymVibeTrack.OFF
        currentWorldStation = ws
        retryCount = 0
        urlIndex = 0
        candidateUrls = listOf(ws.url)

        val p = player ?: run { initPlayer(); player!! }
        p.volume = _state.value.volume
        p.repeatMode = Player.REPEAT_MODE_OFF
        p.shuffleModeEnabled = false

        _state.update {
            it.copy(
                track = GymVibeTrack.OFF,
                isWorldRadio = true,
                worldStation = ws,
                status = MusicPlaybackStatus.BUFFERING,
                nowPlaying = "Connecting to ${ws.flagEmoji} ${ws.country} · ${ws.stationName}…",
                errorMessage = null,
                activeBitrateLabel = "${ws.bitrate}k ${ws.codec}",
            )
        }
        startInForeground()
        prepareCurrentUrl()
        updateMediaSession()
    }

    private fun startTrack(track: GymVibeTrack) {
        cancelReconnect()
        currentWorldStation = null
        currentTrack = track
        retryCount = 0
        urlIndex = 0

        val dataSaver = _state.value.dataSaver
        val p = player ?: run { initPlayer(); player!! }
        p.volume = _state.value.volume

        if (track.isOfflineFolder) {
            val files = SoundCueManager.findOfflineAudioFiles(this)
            _state.update {
                it.copy(
                    track = track,
                    localFileCount = files.size,
                    activeBitrateLabel = track.effectiveBitrateLabel(dataSaver),
                    nowPlaying = "",
                    errorMessage = null,
                )
            }
            if (files.isEmpty()) {
                p.stop()
                p.clearMediaItems()
                _state.update {
                    it.copy(
                        status = MusicPlaybackStatus.ERROR,
                        errorMessage = "Drop MP3/M4A mixes into Android/data/com.attan.forge/files/workout_music/",
                    )
                }
                startInForeground()
                updateMediaSession()
                return
            }
            val items = files.map { fileToMediaItem(it) }
            p.repeatMode = Player.REPEAT_MODE_ALL
            p.shuffleModeEnabled = true
            p.setMediaItems(items, /* resetPosition = */ true)
            p.prepare()
            p.playWhenReady = true
            _state.update {
                it.copy(
                    status = MusicPlaybackStatus.BUFFERING,
                    nowPlaying = files.firstOrNull()?.nameWithoutExtension.orEmpty(),
                )
            }
            startInForeground()
            updateMediaSession()
            return
        }

        candidateUrls = track.urlsFor(dataSaver)
        if (candidateUrls.isEmpty()) {
            stopPlaybackAndSelf()
            return
        }
        p.repeatMode = Player.REPEAT_MODE_OFF
        p.shuffleModeEnabled = false
        _state.update {
            it.copy(
                track = track,
                isWorldRadio = false,
                worldStation = null,
                status = MusicPlaybackStatus.BUFFERING,
                nowPlaying = "Connecting to ${track.label}…",
                errorMessage = null,
                activeBitrateLabel = track.effectiveBitrateLabel(dataSaver),
            )
        }
        startInForeground()
        prepareCurrentUrl()
        updateMediaSession()
    }

    private fun prepareCurrentUrl() {
        val url = candidateUrls.getOrNull(urlIndex) ?: return
        val p = player ?: return
        p.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
        p.prepare()
        p.playWhenReady = true
    }

    private fun scheduleReconnect(delayMs: Long) {
        cancelReconnect()
        val task = Runnable {
            if (currentTrack != GymVibeTrack.OFF && !currentTrack.isOfflineFolder) {
                prepareCurrentUrl()
            }
        }
        reconnectRunnable = task
        mainHandler.postDelayed(task, delayMs)
    }

    private fun cancelReconnect() {
        reconnectRunnable?.let { mainHandler.removeCallbacks(it) }
        reconnectRunnable = null
    }

    private fun cycleStation(step: Int) {
        val playable = GymVibeTrack.entries.filter {
            it != GymVibeTrack.OFF && (!it.isOfflineFolder || SoundCueManager.findOfflineAudioFiles(this).isNotEmpty())
        }
        if (playable.isEmpty()) return
        val curIdx = playable.indexOf(currentTrack)
        val nextIdx = if (curIdx == -1) 0 else (curIdx + step + playable.size) % playable.size
        startTrack(playable[nextIdx])
    }

    private fun fileToMediaItem(file: File): MediaItem {
        val meta = Media3Metadata.Builder().setTitle(file.nameWithoutExtension).build()
        return MediaItem.Builder()
            .setUri(Uri.fromFile(file))
            .setMediaMetadata(meta)
            .build()
    }

    private fun stopPlaybackAndSelf() {
        cancelReconnect()
        currentTrack = GymVibeTrack.OFF
        currentWorldStation = null
        runCatching {
            player?.stop()
            player?.clearMediaItems()
        }
        _state.update {
            it.copy(
                track = GymVibeTrack.OFF,
                isWorldRadio = false,
                worldStation = null,
                status = MusicPlaybackStatus.IDLE,
                nowPlaying = "",
                errorMessage = null,
                activeBitrateLabel = "",
            )
        }
        updateMediaSession()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startInForeground() {
        val notif = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this, NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }
    }

    private fun updateNotification(ongoing: Boolean) {
        if (currentWorldStation == null && currentTrack == GymVibeTrack.OFF) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = buildNotification(ongoing)
        nm.notify(NOTIF_ID, notif)
    }

    private fun buildNotification(ongoing: Boolean = true): Notification {
        val st = _state.value
        val ws = st.worldStation
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this, 10, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPi = actionIntent(ACTION_PREV, 11)
        val togglePi = actionIntent(ACTION_TOGGLE, 12)
        val nextPi = actionIntent(ACTION_NEXT, 13)
        val stopPi = actionIntent(ACTION_STOP, 14)

        val isPlayingOrLoading = st.status == MusicPlaybackStatus.PLAYING || st.status == MusicPlaybackStatus.BUFFERING
        val displayTitle = if (st.isWorldRadio && ws != null) "${ws.flagEmoji} ${ws.country}" else st.track.label
        val subtitle = when {
            !st.errorMessage.isNullOrBlank() -> st.errorMessage
            st.nowPlaying.isNotBlank() -> st.nowPlaying
            st.status == MusicPlaybackStatus.BUFFERING -> "Buffering stream…"
            st.status == MusicPlaybackStatus.PAUSED -> "Paused · tap Play to resume"
            st.isWorldRadio && ws != null -> ws.stationName
            else -> st.track.subtitle
        }
        val badge = when (st.status) {
            MusicPlaybackStatus.PLAYING -> when {
                st.isWorldRadio -> "WORLD"
                st.track.isOfflineFolder -> "OFFLINE"
                else -> "LIVE"
            }
            MusicPlaybackStatus.BUFFERING -> "…"
            MusicPlaybackStatus.PAUSED -> "PAUSED"
            MusicPlaybackStatus.ERROR -> "ERROR"
            MusicPlaybackStatus.IDLE -> ""
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_dumbbell)
            .setContentTitle("$displayTitle  ·  $badge")
            .setContentText(subtitle)
            .setContentIntent(contentPi)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (!st.isWorldRadio) {
            builder.addAction(android.R.drawable.ic_media_previous, "Prev", prevPi)
        }
        builder.addAction(
            if (isPlayingOrLoading) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            if (isPlayingOrLoading) "Pause" else "Play",
            togglePi,
        )
        if (!st.isWorldRadio) {
            builder.addAction(android.R.drawable.ic_media_next, "Next", nextPi)
        }
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
        return builder.build()
    }

    private fun actionIntent(action: String, reqCode: Int): PendingIntent {
        val i = Intent(this, MusicStreamService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this, reqCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun updateMediaSession() {
        val ms = mediaSession ?: return
        val st = _state.value
        val pbState = when (st.status) {
            MusicPlaybackStatus.PLAYING -> PlaybackState.STATE_PLAYING
            MusicPlaybackStatus.BUFFERING -> PlaybackState.STATE_BUFFERING
            MusicPlaybackStatus.PAUSED -> PlaybackState.STATE_PAUSED
            MusicPlaybackStatus.ERROR -> PlaybackState.STATE_ERROR
            MusicPlaybackStatus.IDLE -> PlaybackState.STATE_STOPPED
        }
        val baseActions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP
        val actions = if (st.isWorldRadio) baseActions else (baseActions or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)

        ms.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(pbState, PlaybackState.PLAYBACK_POSITION_UNKNOWN, if (pbState == PlaybackState.STATE_PLAYING) 1f else 0f)
                .build()
        )
        if (st.isWorldRadio && st.worldStation != null) {
            ms.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, st.nowPlaying.ifBlank { st.worldStation.stationName })
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "${st.worldStation.flagEmoji} ${st.worldStation.country} · World Radio")
                    .build()
            )
        } else if (st.track != GymVibeTrack.OFF) {
            ms.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, st.nowPlaying.ifBlank { st.track.label })
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "${st.track.label} · FORGE Radio")
                    .build()
            )
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.music_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.music_channel_desc)
                    setShowBadge(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    override fun onDestroy() {
        cancelReconnect()
        runCatching {
            player?.removeListener(playerListener)
            player?.release()
        }
        player = null
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MusicStreamService"
        const val CHANNEL_ID = "forge_music_channel"
        const val NOTIF_ID = 4202
        private const val MAX_RETRIES = 3

        private const val ACTION_PLAY_STATION = "com.attan.forge.MUSIC_PLAY_STATION"
        private const val ACTION_PLAY_WORLD = "com.attan.forge.MUSIC_PLAY_WORLD"
        private const val ACTION_TOGGLE = "com.attan.forge.MUSIC_TOGGLE"
        private const val ACTION_NEXT = "com.attan.forge.MUSIC_NEXT"
        private const val ACTION_PREV = "com.attan.forge.MUSIC_PREV"
        private const val ACTION_STOP = "com.attan.forge.MUSIC_STOP"
        private const val ACTION_SET_VOLUME = "com.attan.forge.MUSIC_SET_VOLUME"
        private const val ACTION_SET_DATA_SAVER = "com.attan.forge.MUSIC_SET_DATA_SAVER"

        private const val EXTRA_TRACK = "track"
        private const val EXTRA_WORLD_CC = "world_cc"
        private const val EXTRA_VOLUME = "volume"
        private const val EXTRA_DATA_SAVER = "data_saver"

        private val _state = MutableStateFlow(MusicState())
        val state: StateFlow<MusicState> = _state.asStateFlow()

        fun bootstrapDefaults(volume: Float, dataSaver: Boolean, localFileCount: Int) {
            _state.update {
                if (it.track == GymVibeTrack.OFF) {
                    it.copy(volume = volume, dataSaver = dataSaver, localFileCount = localFileCount)
                } else {
                    it.copy(localFileCount = localFileCount)
                }
            }
        }

        fun updateLocalFileCount(count: Int) {
            _state.update { it.copy(localFileCount = count) }
        }

        fun playStation(context: Context, track: GymVibeTrack) {
            val i = Intent(context, MusicStreamService::class.java).apply {
                action = ACTION_PLAY_STATION
                putExtra(EXTRA_TRACK, track.name)
            }
            dispatchForeground(context, i)
        }

        fun playWorldStation(context: Context, station: WorldStation) {
            val i = Intent(context, MusicStreamService::class.java).apply {
                action = ACTION_PLAY_WORLD
                putExtra(EXTRA_WORLD_CC, station.cc)
            }
            dispatchForeground(context, i)
        }

        fun togglePlayPause(context: Context) {
            val i = Intent(context, MusicStreamService::class.java).apply { action = ACTION_TOGGLE }
            runCatching { context.startService(i) }
        }

        fun setVolume(context: Context, volume: Float) {
            _state.update { it.copy(volume = volume) }
            if (_state.value.track != GymVibeTrack.OFF) {
                val i = Intent(context, MusicStreamService::class.java).apply {
                    action = ACTION_SET_VOLUME
                    putExtra(EXTRA_VOLUME, volume)
                }
                runCatching { context.startService(i) }
            }
        }

        fun setDataSaver(context: Context, enabled: Boolean) {
            _state.update {
                it.copy(
                    dataSaver = enabled,
                    activeBitrateLabel = if (it.track == GymVibeTrack.OFF) "" else it.track.effectiveBitrateLabel(enabled),
                )
            }
            if (_state.value.track != GymVibeTrack.OFF) {
                val i = Intent(context, MusicStreamService::class.java).apply {
                    action = ACTION_SET_DATA_SAVER
                    putExtra(EXTRA_DATA_SAVER, enabled)
                }
                runCatching { context.startService(i) }
            }
        }

        fun stop(context: Context) {
            if (!_state.value.isWorldRadio && _state.value.track == GymVibeTrack.OFF && _state.value.status == MusicPlaybackStatus.IDLE) return
            val i = Intent(context, MusicStreamService::class.java).apply { action = ACTION_STOP }
            runCatching { context.startService(i) }
        }

        private fun dispatchForeground(context: Context, intent: Intent) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}

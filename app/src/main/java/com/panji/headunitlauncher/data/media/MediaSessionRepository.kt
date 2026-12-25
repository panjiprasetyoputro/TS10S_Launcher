package com.panji.headunitlauncher.data.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import com.panji.headunitlauncher.media.HeadunitNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MediaQueueItemUi(
    val queueId: Long,
    val title: String,
    val subtitle: String,
)

data class MediaUiState(
    val hasNotificationAccess: Boolean = false,
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "Tidak ada media aktif",
    val artist: String = "Putar lagu di Spotify, YouTube Music, atau pemutar lain",
    val album: String = "",
    val artwork: Bitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val packageName: String? = null,
    val queue: List<MediaQueueItemUi> = emptyList(),
)

class MediaSessionRepository(private val context: Context) {

    private val sessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listenerComponent = ComponentName(context, HeadunitNotificationListenerService::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _mediaState = MutableStateFlow(MediaUiState())
    val mediaState: StateFlow<MediaUiState> = _mediaState.asStateFlow()

    private val observedControllers = mutableListOf<Pair<MediaController, MediaController.Callback>>()
    private var activeController: MediaController? = null
    private var progressJob: Job? = null
    private var isListening = false

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindControllers(controllers.orEmpty())
    }

    fun start() {
        val hasAccess = checkNotificationAccess()
        _mediaState.update { it.copy(hasNotificationAccess = hasAccess) }
        if (!hasAccess) return

        if (!isListening) {
            runCatching {
                sessionManager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
                isListening = true
            }
        }
        refreshSessions()
    }

    fun stop() {
        if (isListening) {
            runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
            isListening = false
        }
        clearObservedControllers()
        activeController = null
        progressJob?.cancel()
        progressJob = null
    }

    fun refreshSessions() {
        val hasAccess = checkNotificationAccess()
        _mediaState.update { it.copy(hasNotificationAccess = hasAccess) }
        if (!hasAccess) return

        val controllers = runCatching {
            sessionManager.getActiveSessions(listenerComponent)
        }.getOrDefault(emptyList())
        bindControllers(controllers)
    }

    fun playPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipToNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun skipToQueueItem(queueId: Long) {
        activeController?.transportControls?.skipToQueueItem(queueId)
    }

    fun getMusicVolume(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
        return am.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    fun getMaxMusicVolume(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 15
        return am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }

    fun setMusicVolume(volume: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceIn(0, max), 0)
        }
    }

    fun isMusicMuted(): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching {
            am.isStreamMute(AudioManager.STREAM_MUSIC) || am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        }.getOrDefault(false)
    }

    fun toggleMuteMusic(): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val currentlyMuted = isMusicMuted()
        runCatching {
            val direction = if (currentlyMuted) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        }
        return !currentlyMuted
    }

    fun resumeIfIdle() {
        val controller = activeController ?: run {
            refreshSessions()
            activeController
        }
        if (controller != null) {
            val state = controller.playbackState?.state
            if (state != PlaybackState.STATE_PLAYING) {
                runCatching { controller.transportControls.play() }
            }
            return
        }
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY, 0))
        }
    }

    fun openActiveMediaApp() {
        val candidates = listOfNotNull(
            _mediaState.value.packageName,
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
        )
        for (pkg in candidates) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg) ?: continue
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(launchIntent) }.isSuccess) return
        }
    }

    fun checkNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        return enabled.contains(listenerComponent.flattenToString()) ||
            enabled.contains(context.packageName)
    }

    private fun bindControllers(controllers: List<MediaController>) {
        clearObservedControllers()
        controllers.forEach { controller ->
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    reselectAndSync()
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    reselectAndSync()
                }

                override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) {
                    reselectAndSync()
                }

                override fun onSessionDestroyed() {
                    refreshSessions()
                }
            }
            runCatching {
                controller.registerCallback(cb)
                observedControllers.add(controller to cb)
            }
        }
        reselectAndSync(controllers)
    }

    private fun reselectAndSync(sourceList: List<MediaController> = observedControllers.map { it.first }) {
        val selected = selectPrimaryController(sourceList)
        activeController = selected
        syncFromController(selected)
    }

    private fun clearObservedControllers() {
        observedControllers.forEach { (controller, cb) ->
            runCatching { controller.unregisterCallback(cb) }
        }
        observedControllers.clear()
    }

    private fun syncFromController(controller: MediaController?) {
        if (controller == null) {
            progressJob?.cancel()
            _mediaState.update {
                MediaUiState(hasNotificationAccess = checkNotificationAccess())
            }
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Media Aktif"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: controller.packageName
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = interpolatePositionMs(playback, durationMs)
        val queueItems = runCatching {
            controller.queue.orEmpty().take(10).mapNotNull { item ->
                val desc = item.description
                val itemTitle = desc.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val itemSubtitle = desc.subtitle?.toString().orEmpty()
                MediaQueueItemUi(
                    queueId = item.queueId,
                    title = itemTitle,
                    subtitle = itemSubtitle,
                )
            }
        }.getOrDefault(emptyList())

        _mediaState.update {
            MediaUiState(
                hasNotificationAccess = true,
                isActive = true,
                isPlaying = isPlaying,
                title = title,
                artist = artist,
                album = album,
                artwork = artwork,
                durationMs = durationMs,
                positionMs = positionMs,
                packageName = controller.packageName,
                queue = queueItems,
            )
        }

        manageProgressTicker(isPlaying, durationMs)
    }

    private fun manageProgressTicker(isPlaying: Boolean, durationMs: Long) {
        progressJob?.cancel()
        if (!isPlaying || durationMs <= 0L) return
        progressJob = scope.launch {
            while (true) {
                delay(1000L)
                val controller = activeController ?: break
                val playback = controller.playbackState ?: break
                val interpolated = interpolatePositionMs(playback, durationMs)
                _mediaState.update { it.copy(positionMs = interpolated) }
            }
        }
    }

    private fun interpolatePositionMs(playback: PlaybackState?, durationMs: Long): Long {
        if (playback == null) return 0L
        val basePos = playback.position.coerceAtLeast(0L)
        val raw = if (playback.state == PlaybackState.STATE_PLAYING && playback.lastPositionUpdateTime > 0L) {
            val elapsed = (SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime).coerceAtLeast(0L)
            basePos + (elapsed * playback.playbackSpeed).toLong()
        } else {
            basePos
        }
        return if (durationMs > 0L) raw.coerceIn(0L, durationMs) else raw.coerceAtLeast(0L)
    }

    companion object {
        internal fun selectPrimaryController(controllers: List<MediaController>): MediaController? {
            if (controllers.isEmpty()) return null
            val descriptors = controllers.map { controller ->
                val title = controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: controller.metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                Triple(controller.packageName, controller.playbackState?.state, title)
            }
            val index = selectPrimaryIndexWithMetadata(descriptors)
            return if (index in controllers.indices) controllers[index] else null
        }

        internal fun selectPrimaryIndex(playbackStates: List<Int?>): Int {
            return selectPrimaryIndexWithMetadata(
                playbackStates.map { Triple("com.example.player", it, "Track") },
            )
        }

        internal fun selectPrimaryIndexWithMetadata(
            sessions: List<Triple<String, Int?, String?>>,
        ): Int {
            if (sessions.isEmpty()) return -1

            fun isIdleStub(item: Triple<String, Int?, String?>): Boolean {
                val (pkg, state, title) = item
                val isTopwayStub = pkg == "com.tw.bt" || pkg == "com.tw.music"
                val isStoppedOrNull = state == null || state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED
                val isUnknownTitle = title.isNullOrBlank() || title.equals("Unknown", ignoreCase = true)
                return isTopwayStub && isStoppedOrNull && isUnknownTitle
            }

            val validIndices = sessions.indices.filterNot { isIdleStub(sessions[it]) }
            if (validIndices.isEmpty()) return -1

            return validIndices.firstOrNull { sessions[it].second == PlaybackState.STATE_PLAYING }
                ?: validIndices.firstOrNull { sessions[it].second == PlaybackState.STATE_PAUSED }
                ?: validIndices.firstOrNull()
                ?: -1
        }
    }
}

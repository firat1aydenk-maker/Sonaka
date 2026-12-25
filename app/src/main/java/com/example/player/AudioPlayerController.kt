package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class SoundPreset(val label: String) {
    FLAT("Düz"),
    BASS("Bas Güçlü"),
    VOCAL("Vokal"),
    NIGHT("Gece"),
    LOUD("Canlı")
}

data class PlayerState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int = 0,
    val soundPreset: SoundPreset = SoundPreset.FLAT,
    val autoplayEnabled: Boolean = true,
    val trackSwitchCount: Int = 0,
    val errorMessage: String? = null
)

class AudioPlayerController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingTrack: Track? = null
    private var pendingPlayAfterConnect: Boolean = false

    private var customBassBoostMb: Int = 450
    private var customLoudGainMb: Int = 700
    private var backgroundEnabled: Boolean = true

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = mediaController ?: return
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true, errorMessage = null) }
                Player.STATE_READY -> _state.update {
                    val duration = player.duration.takeIf { d -> d > 0L }
                        ?: ((it.currentTrack?.durationSec ?: 0L) * 1000L)
                    it.copy(isBuffering = false, durationMs = duration, errorMessage = null)
                }
                Player.STATE_ENDED -> handleTrackEnded()
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressTicker() else stopProgressTicker()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Ses akışı oynatılamadı. Bağlantıyı kontrol edin."
                )
            }
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = mediaController
        if (existing != null) {
            onReady(existing)
            return
        }
        if (controllerFuture == null) {
            val sessionToken = SessionToken(
                appContext,
                ComponentName(appContext, PlaybackService::class.java)
            )
            val future = MediaController.Builder(appContext, sessionToken).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { controller ->
                            mediaController = controller
                            controller.addListener(listener)
                            val track = pendingTrack
                            val shouldPlay = pendingPlayAfterConnect
                            pendingTrack = null
                            pendingPlayAfterConnect = false
                            if (track != null && shouldPlay) {
                                dispatchStreamToPlayer(controller, track)
                            }
                        }
                        .onFailure {
                            controllerFuture = null
                            _state.update {
                                it.copy(
                                    isBuffering = false,
                                    isPlaying = false,
                                    errorMessage = "Arka plan oynatıcı servisi başlatılamadı."
                                )
                            }
                        }
                },
                ContextCompat.getMainExecutor(appContext)
            )
        }
    }

    fun updatePluginDefaults(
        bassBoostMb: Int,
        loudGainMb: Int,
        backgroundPlaybackEnabled: Boolean,
        stopOnTaskRemoved: Boolean
    ) {
        customBassBoostMb = bassBoostMb.coerceIn(0, 1200)
        customLoudGainMb = loudGainMb.coerceIn(0, 1200)
        backgroundEnabled = backgroundPlaybackEnabled
        PlaybackService.stopOnTaskRemovedSetting = !backgroundPlaybackEnabled || stopOnTaskRemoved
        applySoundPreset(_state.value.soundPreset)
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        val current = _state.value.currentTrack
        if (current?.id == track.id && track.id.isNotBlank() && _state.value.errorMessage == null) {
            togglePlayPause()
            return
        }
        val activeQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        val idx = activeQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        loadAndPlay(activeQueue, idx)
    }

    fun togglePlayPause() {
        val controller = mediaController
        val track = _state.value.currentTrack ?: return
        if (controller == null) {
            startStream(track)
            return
        }
        if (controller.playbackState == Player.STATE_ENDED) {
            controller.seekTo(0L)
            controller.play()
        } else if (controller.isPlaying) {
            controller.pause()
        } else if (controller.playbackState == Player.STATE_IDLE) {
            startStream(track)
        } else {
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val max = _state.value.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        val clamped = positionMs.coerceIn(0L, max)
        controller.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipBy(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun skipNext() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = when {
            s.shuffleEnabled && s.queue.size > 1 -> {
                var candidate = s.queue.indices.random()
                if (candidate == s.currentIndex) candidate = (candidate + 1) % s.queue.size
                candidate
            }
            s.currentIndex + 1 < s.queue.size -> s.currentIndex + 1
            s.repeatMode == RepeatMode.ALL -> 0
            else -> 0
        }
        loadAndPlay(s.queue, nextIndex)
    }

    fun skipPrevious() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (s.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val prevIndex = if (s.currentIndex - 1 >= 0) s.currentIndex - 1 else s.queue.lastIndex
        loadAndPlay(s.queue, prevIndex)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        runCatching { mediaController?.setPlaybackSpeed(clamped) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        var remaining = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
        sleepTimerJob = scope.launch {
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            mediaController?.pause()
            _state.update { it.copy(sleepTimerRemainingSec = 0, isPlaying = false) }
        }
    }

    fun setSoundPreset(preset: SoundPreset) {
        _state.update { it.copy(soundPreset = preset) }
        applySoundPreset(preset)
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        _state.update { it.copy(autoplayEnabled = enabled) }
    }

    private fun applySoundPreset(preset: SoundPreset) {
        val gainMb = when (preset) {
            SoundPreset.FLAT -> 0
            SoundPreset.BASS -> customBassBoostMb
            SoundPreset.VOCAL -> 250
            SoundPreset.NIGHT -> -150
            SoundPreset.LOUD -> customLoudGainMb
        }
        PlaybackService.updateSoundGain(gainMb, preset != SoundPreset.FLAT)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun stopAndClear() {
        stopProgressTicker()
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        pendingTrack = null
        pendingPlayAfterConnect = false
        mediaController?.let {
            it.stop()
            it.clearMediaItems()
        }
        _state.value = PlayerState()
    }

    private fun handleTrackEnded() {
        val s = _state.value
        when (s.repeatMode) {
            RepeatMode.ONE -> {
                mediaController?.let {
                    it.seekTo(0L)
                    it.play()
                }
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                if (s.autoplayEnabled && s.currentIndex + 1 < s.queue.size) {
                    skipNext()
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }
        }
    }

    private fun loadAndPlay(queue: List<Track>, index: Int) {
        val track = queue.getOrNull(index) ?: return
        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = index,
                isBuffering = !track.audioUrl.startsWith("file://"),
                positionMs = 0L,
                durationMs = track.durationSec * 1000L,
                trackSwitchCount = it.trackSwitchCount + 1,
                errorMessage = null
            )
        }
        startStream(track)
    }

    private fun startStream(track: Track) {
        pendingTrack = track
        pendingPlayAfterConnect = true
        ensureController { controller ->
            pendingTrack = null
            pendingPlayAfterConnect = false
            dispatchStreamToPlayer(controller, track)
        }
    }

    private fun dispatchStreamToPlayer(controller: MediaController, track: Track) {
        try {
            val metadataBuilder = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album.ifBlank { track.genre })
            if (track.coverUrl.startsWith("https://") || track.coverUrl.startsWith("file://")) {
                runCatching { metadataBuilder.setArtworkUri(Uri.parse(track.coverUrl)) }
            }
            val mediaItem = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(Uri.parse(track.audioUrl))
                .setMediaMetadata(metadataBuilder.build())
                .build()
            controller.setMediaItem(mediaItem)
            controller.setPlaybackSpeed(_state.value.playbackSpeed)
            controller.prepare()
            controller.play()
            applySoundPreset(_state.value.soundPreset)
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Geçersiz ses bağlantısı veya dosya bulunamadı."
                )
            }
        }
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (true) {
                val player = mediaController ?: break
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                _state.update { it.copy(positionMs = pos, durationMs = dur) }
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressTicker()
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        mediaController?.removeListener(listener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        scope.cancel()
    }
}

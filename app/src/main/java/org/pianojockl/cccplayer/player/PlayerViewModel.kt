package org.pianojockl.cccplayer.player

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.pianojockl.cccplayer.CccPlayerApplication
import org.pianojockl.cccplayer.domain.WatchProgress
import org.pianojockl.cccplayer.ui.formatDuration

data class PlayerUiState(
    val title: String = "",
    val subtitle: String = "",
    val live: Boolean = false,
    val isPlaying: Boolean = false,
    val buffering: Boolean = true,
    val ended: Boolean = false,
    val error: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val volumePercent: Int = 100,
    val resumeNotice: String? = null,
)

@androidx.annotation.OptIn(UnstableApi::class)
class PlayerViewModel(
    application: Application,
    private val session: PlayerSession,
) : AndroidViewModel(application) {

    private val container = (application as CccPlayerApplication).container
    private val repository = container.repository
    private val settings = container.settings

    private val boostProcessor = BoostLimiterAudioProcessor()

    val player: ExoPlayer = ExoPlayer.Builder(application, BoostRenderersFactory(application, boostProcessor))
        .build()

    private val _state = MutableStateFlow(
        PlayerUiState(
            title = session.title,
            subtitle = session.subtitleLine(),
            live = session.live,
            durationMs = session.durationMs.coerceAtLeast(0L),
            volumePercent = 100,
        ),
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var pendingResumeMs: Long = 0L
    private var resumeApplied: Boolean = session.live
    private var saveGuardUntilElapsed: Long = 0L
    private var progressJob: Job? = null
    private var lastSaveAt: Long = 0L

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> {
                    _state.update { it.copy(buffering = false, error = null) }
                    applyPendingResume()
                }
                Player.STATE_BUFFERING -> _state.update { it.copy(buffering = true) }
                Player.STATE_ENDED -> {
                    _state.update { it.copy(ended = true, isPlaying = false, buffering = false) }
                    maybeSave(ended = true)
                }
                Player.STATE_IDLE -> _state.update { it.copy(buffering = false) }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) {
                maybeSave(ended = player.playbackState == Player.STATE_ENDED)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    buffering = false,
                    error = "Wiedergabe fehlgeschlagen: ${error.errorCodeName}",
                )
            }
        }
    }

    init {
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        player.setHandleAudioBecomingNoisy(true)
        player.addListener(listener)
        applyVolume(_state.value.volumePercent)

        viewModelScope.launch {
            val savedVolume = runCatching { settings.volumePercent.first() }.getOrDefault(100)
            applyVolume(savedVolume)
        }

        viewModelScope.launch {
            if (!session.live && session.eventSlug.isNotBlank() && session.language.isNotBlank()) {
                val entry = runCatching { repository.historyEntry(session.eventSlug, session.language) }.getOrNull()
                pendingResumeMs = WatchProgress.resumePosition(entry)
            }
            val mediaItem = MediaItem.Builder()
                .setUri(session.url)
                .setMediaId(if (session.live) "live" else session.historyKey)
                .build()
            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
        }

        viewModelScope.launch {
            while (isActive) {
                delay(250L)
                refreshTick()
            }
        }
    }

    fun togglePlay() {
        when {
            player.playbackState == Player.STATE_ENDED -> {
                player.seekTo(0L)
                player.play()
            }
            player.isPlaying -> player.pause()
            else -> player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        if (session.live) return
        val duration = resolvedDuration()
        val target = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        player.seekTo(target)
        _state.update { it.copy(positionMs = target, ended = false) }
        if (!player.isPlaying) maybeSave()
    }

    fun seekBy(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun setVolumePercent(percent: Int, persist: Boolean) {
        applyVolume(percent)
        if (persist) commitVolume()
    }

    fun commitVolume() {
        val value = _state.value.volumePercent
        viewModelScope.launch {
            withContext(NonCancellable) {
                runCatching { settings.setVolumePercent(value) }
            }
        }
    }

    fun retry() {
        _state.update { it.copy(error = null, buffering = true, ended = false) }
        player.prepare()
        player.playWhenReady = true
    }

    fun clearResumeNotice() {
        _state.update { it.copy(resumeNotice = null) }
    }

    fun saveNow() {
        maybeSave(ended = player.playbackState == Player.STATE_ENDED)
    }

    fun onHostStopped() {
        if (!session.live) {
            saveNow()
        }
        if (player.isPlaying) {
            player.pause()
        }
    }

    private fun applyVolume(percent: Int) {
        val clamped = percent.coerceIn(0, MAX_VOLUME_PERCENT)
        val factor = clamped / 100f
        player.volume = factor.coerceIn(0f, 1f)
        boostProcessor.gain = factor.coerceAtLeast(1f)
        _state.update { it.copy(volumePercent = clamped) }
    }

    private fun applyPendingResume() {
        if (resumeApplied) return
        resumeApplied = true
        // Give ExoPlayer time to finish applying the seek before any ticker/stop
        // save reads currentPosition; otherwise a fresh resume could be replaced
        // by the initial 0 ms position.
        saveGuardUntilElapsed = SystemClock.elapsedRealtime() + RESUME_SAVE_GUARD_MS
        if (pendingResumeMs <= 0L) return
        val duration = resolvedDuration()
        val target = WatchProgress.clampResume(pendingResumeMs, duration)
        if (target > 0L) {
            player.seekTo(target)
            _state.update {
                it.copy(
                    positionMs = target,
                    resumeNotice = "Fortgesetzt bei ${formatDuration(target)}",
                )
            }
        }
        pendingResumeMs = 0L
    }

    private fun saveAllowed(ended: Boolean): Boolean =
        ended || SystemClock.elapsedRealtime() >= saveGuardUntilElapsed

    private suspend fun refreshTick() {
        val duration = resolvedDuration()
        val position = player.currentPosition.coerceAtLeast(0L)
        _state.update {
            it.copy(
                positionMs = position,
                durationMs = duration,
                bufferedMs = player.bufferedPosition.coerceAtLeast(0L),
                isPlaying = player.isPlaying,
                buffering = player.playbackState == Player.STATE_BUFFERING && it.error == null,
                ended = player.playbackState == Player.STATE_ENDED,
            )
        }
        val now = System.currentTimeMillis()
        if (player.isPlaying && now - lastSaveAt >= SAVE_INTERVAL_MS) {
            maybeSave(ended = false)
        }
    }

    private fun resolvedDuration(): Long {
        val playerDuration = player.duration
        return if (playerDuration != C.TIME_UNSET && playerDuration > 0L) {
            playerDuration
        } else {
            _state.value.durationMs
        }
    }

    private fun maybeSave(ended: Boolean = false) {
        if (session.live || !resumeApplied) return
        if (session.eventSlug.isBlank() || session.language.isBlank()) return
        val isEnded = ended || player.playbackState == Player.STATE_ENDED
        if (!saveAllowed(isEnded)) return
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = resolvedDuration()
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            runCatching {
                repository.recordProgress(
                    meta = session.playbackMeta,
                    positionMs = position,
                    durationMs = duration,
                    ended = isEnded,
                )
            }
            lastSaveAt = System.currentTimeMillis()
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        if (!session.live && resumeApplied && session.eventSlug.isNotBlank() && session.language.isNotBlank()) {
            val position = player.currentPosition.coerceAtLeast(0L)
            val duration = resolvedDuration()
            val ended = player.playbackState == Player.STATE_ENDED
            if (saveAllowed(ended)) {
                runBlocking(Dispatchers.IO) {
                    runCatching {
                        repository.recordProgress(
                            meta = session.playbackMeta,
                            positionMs = position,
                            durationMs = duration,
                            ended = ended,
                        )
                    }
                }
            }
        }
        player.removeListener(listener)
        player.release()
        super.onCleared()
    }

    companion object {
        const val MAX_VOLUME_PERCENT = 200
        private const val SAVE_INTERVAL_MS = 3_000L
        private const val RESUME_SAVE_GUARD_MS = 1_500L
    }
}

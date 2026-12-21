package com.example.musicclient.player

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
import com.example.musicclient.data.InnerTubeClient
import com.example.musicclient.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlayerController(
    context: Context,
    private val innerTube: InnerTubeClient
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _streamQuality = MutableStateFlow("Opus • Ready")
    val streamQuality: StateFlow<String> = _streamQuality.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            _isPlaying.value = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _isBuffering.value = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) {
                _durationMs.value = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _isBuffering.value = false
            _isPlaying.value = false
            val detail = error.cause?.message?.take(80)
            _statusMessage.value = if (!detail.isNullOrBlank()) {
                "Playback error: $detail"
            } else {
                "Playback error: ${error.errorCodeName}"
            }
        }
    }

    fun connect() {
        val token = SessionToken(appContext, ComponentName(appContext, MusicService::class.java))
        controllerFuture = MediaController.Builder(appContext, token).buildAsync().also { future ->
            future.addListener({
                runCatching {
                    mediaController = future.get().also { mc ->
                        mc.addListener(listener)
                        startProgressLoop()
                    }
                }
            }, ContextCompat.getMainExecutor(appContext))
        }
    }

    fun playTrack(track: Track) {
        _currentTrack.value = track
        _positionMs.value = 0L
        _durationMs.value = track.durationSec * 1000L
        _isBuffering.value = true
        _statusMessage.value = null

        if (track.id.startsWith("sample_")) {
            _isBuffering.value = false
            _isPlaying.value = true
            _streamQuality.value = "Preview"
            _statusMessage.value = "Sample track — search to stream live audio"
            return
        }

        scope.launch {
            val streamResult = innerTube.resolveAudioStream(track.id)
            streamResult.onSuccess { stream ->
                val mc = mediaController
                if (mc != null) {
                    val metadata = MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .apply {
                            track.artworkUrl?.let { setArtworkUri(Uri.parse(it)) }
                        }
                        .build()

                    val item = MediaItem.Builder()
                        .setMediaId(track.id)
                        .setUri(stream.url)
                        .setMimeType(stream.mimeType)
                        .setMediaMetadata(metadata)
                        .build()

                    MusicService.activeUserAgent = stream.userAgent
                    _streamQuality.value = if (stream.bitrateKbps > 0) "Audio ${stream.bitrateKbps} kbps" else stream.mimeType
                    mc.setMediaItem(item)
                    mc.prepare()
                    mc.play()
                }
            }.onFailure { err ->
                _isBuffering.value = false
                _isPlaying.value = false
                _statusMessage.value = err.message ?: "Could not load stream"
            }
        }
    }

    fun togglePlayPause() {
        val mc = mediaController
        val cur = _currentTrack.value
        if (cur != null && cur.id.startsWith("sample_")) {
            _isPlaying.value = !_isPlaying.value
            return
        }
        if (mc != null) {
            if (mc.isPlaying) mc.pause() else mc.play()
        }
    }

    fun seekToFraction(fraction: Float) {
        val dur = _durationMs.value.coerceAtLeast(1L)
        val target = (fraction.coerceIn(0f, 1f) * dur).toLong()
        _positionMs.value = target
        mediaController?.seekTo(target)
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mc = mediaController
                if (mc != null && mc.isPlaying) {
                    _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
                    val d = mc.duration
                    if (d > 0) _durationMs.value = d
                } else if (_isPlaying.value && _currentTrack.value?.id?.startsWith("sample_") == true) {
                    val dur = _durationMs.value.coerceAtLeast(1000L)
                    _positionMs.value = (_positionMs.value + 500L).coerceAtMost(dur)
                }
                delay(500L)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
    }
}

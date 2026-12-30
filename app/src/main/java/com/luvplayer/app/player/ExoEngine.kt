package com.luvplayer.app.player

import android.content.Context
import android.view.SurfaceView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ExoEngine(context: Context) : PlayerEngine {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val renderersFactory = NextRenderersFactory(appContext)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

    private val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setRenderersFactory(renderersFactory)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .build()

    private val mediaSession: MediaSession = MediaSession.Builder(appContext, player)
        .setId("LuvPlayer")
        .build()

    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var progressJob: Job? = null
    private var trackOverrides: Map<String, TrackSelectionOverride> = emptyMap()
    private var attachedSurface: SurfaceView? = null

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    ended = playbackState == Player.STATE_ENDED,
                )
            }
            refreshProgress()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressUpdates() else {
                stopProgressUpdates()
                refreshProgress()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _state.update {
                it.copy(
                    currentIndex = player.currentMediaItemIndex,
                    ended = false,
                    errorMessage = null,
                )
            }
            refreshProgress()
            refreshTracks()
        }

        override fun onTracksChanged(tracks: Tracks) {
            refreshTracks()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    errorMessage = error.localizedMessage ?: error.errorCodeName,
                    isBuffering = false,
                    isPlaying = false,
                )
            }
        }
    }

    init {
        player.addListener(listener)
    }

    override fun setPlaylist(items: List<PlaybackItem>, startIndex: Int) {
        if (items.isEmpty()) {
            stop()
            return
        }
        val safeStart = startIndex.coerceIn(0, items.lastIndex)
        _state.value = PlayerState(playlist = items, currentIndex = safeStart)
        val mediaItems = items.map { item ->
            MediaItem.Builder()
                .setUri(item.uri)
                .setMediaId(item.mediaId.toString())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(item.title).build())
                .build()
        }
        player.setMediaItems(mediaItems, safeStart, 0L)
        player.prepare()
        player.playWhenReady = true
    }

    override fun play() {
        val current = _state.value
        if (current.ended) {
            player.seekTo(current.currentIndex.coerceAtLeast(0), 0L)
        }
        player.play()
    }

    override fun pause() {
        player.pause()
    }

    override fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped, ended = false) }
    }

    override fun playNext() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        }
    }

    override fun playPrevious() {
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            player.play()
        }
    }

    override fun selectAudioTrack(trackId: String) {
        val override = trackOverrides[trackId] ?: return
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .addOverride(override)
            .build()
    }

    override fun attachVideoSurface(view: SurfaceView) {
        if (attachedSurface !== view) {
            attachedSurface = view
        }
        player.setVideoSurfaceView(view)
    }

    override fun detachVideoSurface(view: SurfaceView) {
        if (attachedSurface === view) {
            attachedSurface = null
            player.clearVideoSurfaceView(view)
        }
    }

    override fun stop() {
        stopProgressUpdates()
        player.stop()
        player.clearMediaItems()
        trackOverrides = emptyMap()
        _state.value = PlayerState()
    }

    override fun release() {
        stopProgressUpdates()
        scope.cancel()
        player.removeListener(listener)
        mediaSession.release()
        player.release()
    }

    private fun startProgressUpdates() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                refreshProgress()
                delay(PROGRESS_INTERVAL_MS)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun refreshProgress() {
        val position = player.currentPosition.coerceAtLeast(0L)
        val length = player.duration.takeIf { it > 0L && it != C.TIME_UNSET }
            ?: _state.value.currentItem?.durationHintMs
            ?: 0L
        _state.update { it.copy(positionMs = position, durationMs = length) }
    }

    private fun refreshTracks() {
        val overrides = mutableMapOf<String, TrackSelectionOverride>()
        val options = mutableListOf<AudioTrackOption>()
        var selectedId: String? = null

        if (player.currentTracks.groups.isNotEmpty()) {
            player.currentTracks.groups.forEachIndexed { groupIndex, group ->
                if (group.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
                for (trackIndex in 0 until group.length) {
                    if (!group.isTrackSupported(trackIndex)) continue
                    val format = group.getTrackFormat(trackIndex)
                    val id = format.id ?: "audio:$groupIndex:$trackIndex"
                    options += AudioTrackOption(id = id, label = describeTrack(format, options.size + 1))
                    overrides[id] = TrackSelectionOverride(group.mediaTrackGroup, trackIndex)
                    if (group.isTrackSelected(trackIndex)) selectedId = id
                }
            }
        }

        trackOverrides = overrides
        _state.update {
            it.copy(
                audioTracks = options,
                selectedAudioTrackId = selectedId ?: options.firstOrNull()?.id,
            )
        }
    }

    private fun describeTrack(format: Format, number: Int): String {
        val label = format.label?.takeIf { it.isNotBlank() }
        val language = format.language?.takeIf { it.isNotBlank() && it != "und" && it != "zxx" }
        val channels = format.channelCount.takeIf { it > 0 }?.let { "${it}ch" }
        val parts = listOfNotNull(label ?: language, channels)
        return if (parts.isEmpty()) "Audio $number" else parts.joinToString(" • ")
    }

    private companion object {
        const val PROGRESS_INTERVAL_MS = 250L
    }
}

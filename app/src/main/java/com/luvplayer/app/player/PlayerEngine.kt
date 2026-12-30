package com.luvplayer.app.player

import android.view.SurfaceView
import kotlinx.coroutines.flow.StateFlow

data class PlaybackItem(
    val uri: String,
    val title: String,
    val mediaId: Long,
    val durationHintMs: Long = 0L,
)

data class AudioTrackOption(
    val id: String,
    val label: String,
)

data class PlayerState(
    val playlist: List<PlaybackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val audioTracks: List<AudioTrackOption> = emptyList(),
    val selectedAudioTrackId: String? = null,
    val ended: Boolean = false,
    val errorMessage: String? = null,
) {
    val currentItem: PlaybackItem? get() = playlist.getOrNull(currentIndex)
    val hasNext: Boolean get() = currentIndex in 0 until playlist.lastIndex
    val hasPrevious: Boolean get() = currentIndex > 0
}

interface PlayerEngine {
    val state: StateFlow<PlayerState>

    fun setPlaylist(items: List<PlaybackItem>, startIndex: Int)
    fun play()
    fun pause()
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun playNext()
    fun playPrevious()
    fun selectAudioTrack(trackId: String)
    fun attachVideoSurface(view: SurfaceView)
    fun detachVideoSurface(view: SurfaceView)
    fun stop()
    fun release()
}

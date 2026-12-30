package com.luvplayer.app.ui.player

import android.app.Application
import android.view.SurfaceView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luvplayer.app.data.ResumeLogic
import com.luvplayer.app.data.ResumeRepository
import com.luvplayer.app.player.ExoEngine
import com.luvplayer.app.player.PlaybackItem
import com.luvplayer.app.player.PlayerEngine
import com.luvplayer.app.player.PlayerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val engine: PlayerEngine = ExoEngine(application.applicationContext)
    private val resumeRepository = ResumeRepository(application.applicationContext)

    val state: StateFlow<PlayerState> = engine.state

    private var sessionJob: Job? = null

    fun open(items: List<PlaybackItem>, startIndex: Int) {
        if (items.isEmpty()) return
        val safeStart = startIndex.coerceIn(0, items.lastIndex)
        val item = items[safeStart]

        sessionJob?.cancel()
        engine.setPlaylist(items, safeStart)

        sessionJob = viewModelScope.launch {
            val saved = runCatching { resumeRepository.get(item.mediaId) }.getOrNull()
            val decision = ResumeLogic.decide(
                savedPositionMs = saved?.positionMs,
                durationMs = if (item.durationHintMs > 0) item.durationHintMs else (saved?.durationMs ?: 0L),
            )
            if (decision.shouldResume) {
                engine.seekTo(decision.positionMs)
            }
            while (isActive) {
                delay(SAVE_INTERVAL_MS)
                saveCurrentPosition()
            }
        }
    }

    fun togglePlayPause() = engine.togglePlayPause()

    fun pause() = engine.pause()

    fun seekTo(positionMs: Long) = engine.seekTo(positionMs)

    fun playNext() {
        saveCurrentPosition()
        engine.playNext()
    }

    fun playPrevious() {
        saveCurrentPosition()
        engine.playPrevious()
    }

    fun selectAudioTrack(trackId: String) = engine.selectAudioTrack(trackId)

    fun attachVideoSurface(view: SurfaceView) = engine.attachVideoSurface(view)

    fun detachVideoSurface(view: SurfaceView) = engine.detachVideoSurface(view)

    fun stop() {
        saveCurrentPosition()
        sessionJob?.cancel()
        sessionJob = null
        engine.stop()
    }

    fun onStop() {
        if (engine.state.value.isPlaying) {
            engine.pause()
        }
        saveCurrentPosition()
    }

    private fun saveCurrentPosition() {
        val current = engine.state.value
        val item = current.currentItem ?: return
        if (current.positionMs <= 0L && current.durationMs <= 0L) return
        val positionToSave = ResumeLogic.positionToSave(current.positionMs, current.durationMs)
        resumeRepository.saveAsync(item.mediaId, positionToSave, current.durationMs)
    }

    override fun onCleared() {
        saveCurrentPosition()
        engine.release()
        super.onCleared()
    }

    private companion object {
        const val SAVE_INTERVAL_MS = 5_000L
    }
}

package com.luvplayer.app.ui.library

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luvplayer.app.data.MediaStoreVideoRepository
import com.luvplayer.app.data.PermissionState
import com.luvplayer.app.data.VideoFolder
import com.luvplayer.app.data.VideoItem
import com.luvplayer.app.data.VideoLibrary
import com.luvplayer.app.data.VideoPermissions
import com.luvplayer.app.data.VideoRepository
import com.luvplayer.app.data.VideoSortOrder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val permission: PermissionState = PermissionState.UNKNOWN,
    val isLoading: Boolean = false,
    val query: String = "",
    val sortOrder: VideoSortOrder = VideoSortOrder.NAME,
    val sortAscending: Boolean = true,
    val folders: List<VideoFolder> = emptyList(),
    val collapsedFolders: Set<String> = emptySet(),
    val error: String? = null,
) {
    val totalVideos: Int get() = folders.sumOf { it.videos.size }
    val hasVideos: Boolean get() = folders.isNotEmpty()
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: VideoRepository = MediaStoreVideoRepository(application.applicationContext)

    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    private var allVideos: List<VideoItem> = emptyList()
    private var loadJob: Job? = null

    fun checkInitialPermission() {
        val context = getApplication<Application>()
        val granted = VideoPermissions.requiredPermissions().associateWith { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
        val evaluated = VideoPermissions.evaluate(Build.VERSION.SDK_INT) { permission ->
            granted[permission] == true
        }
        val newState = when (evaluated) {
            PermissionState.GRANTED, PermissionState.PARTIAL -> evaluated
            PermissionState.DENIED ->
                if (_state.value.permission == PermissionState.UNKNOWN) {
                    PermissionState.UNKNOWN
                } else {
                    PermissionState.DENIED
                }
            PermissionState.UNKNOWN -> PermissionState.UNKNOWN
        }
        applyPermission(newState)
    }

    fun onPermissionResult(permissionState: PermissionState) {
        applyPermission(permissionState)
    }

    private fun applyPermission(newState: PermissionState) {
        val previous = _state.value.permission
        _state.update { it.copy(permission = newState) }
        val hasAccess = newState == PermissionState.GRANTED || newState == PermissionState.PARTIAL
        val hadAccess = previous == PermissionState.GRANTED || previous == PermissionState.PARTIAL
        if (hasAccess && (!hadAccess || previous != newState)) {
            refresh()
        } else if (!hasAccess && hadAccess) {
            allVideos = emptyList()
            _state.update { it.copy(folders = emptyList(), isLoading = false, error = null) }
        }
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching { repository.loadVideos() }
                .onSuccess { videos ->
                    allVideos = videos
                    _state.update { it.copy(isLoading = false, error = null) }
                    rearrange()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Could not read videos",
                        )
                    }
                }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
        rearrange()
    }

    fun setSortOrder(order: VideoSortOrder) {
        _state.update { it.copy(sortOrder = order) }
        rearrange()
    }

    fun toggleSortDirection() {
        _state.update { it.copy(sortAscending = !it.sortAscending) }
        rearrange()
    }

    fun toggleFolder(name: String) {
        _state.update { state ->
            val collapsed = state.collapsedFolders
            state.copy(
                collapsedFolders = if (name in collapsed) collapsed - name else collapsed + name,
            )
        }
    }

    private fun rearrange() {
        val current = _state.value
        val folders = VideoLibrary.arrange(
            videos = allVideos,
            query = current.query,
            order = current.sortOrder,
            ascending = current.sortAscending,
        )
        _state.update { it.copy(folders = folders) }
    }
}

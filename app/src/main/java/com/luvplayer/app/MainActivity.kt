package com.luvplayer.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luvplayer.app.player.PlaybackItem
import com.luvplayer.app.ui.library.LibraryScreen
import com.luvplayer.app.ui.library.LibraryViewModel
import com.luvplayer.app.ui.player.PlayerScreen
import com.luvplayer.app.ui.player.PlayerViewModel

class MainActivity : ComponentActivity() {
    private val playerViewModel: PlayerViewModel by viewModels()
    private val incomingUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    playerViewModel.onStop()
                }
            },
        )
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    LuvPlayerApp(
                        playerViewModel = playerViewModel,
                        incomingUri = incomingUri,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { incomingUri.value = it }
        }
    }
}

@Composable
private fun LuvPlayerApp(
    playerViewModel: PlayerViewModel,
    incomingUri: MutableState<Uri?>,
) {
    val libraryViewModel: LibraryViewModel = viewModel()
    val context = LocalContext.current
    var playerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(incomingUri.value) {
        val uri = incomingUri.value ?: return@LaunchedEffect
        incomingUri.value = null
        val item = externalPlaybackItem(context, uri)
        playerViewModel.open(listOf(item), 0)
        playerOpen = true
    }

    if (playerOpen) {
        PlayerScreen(
            viewModel = playerViewModel,
            onBack = {
                playerViewModel.stop()
                playerOpen = false
            },
        )
    } else {
        LibraryScreen(
            viewModel = libraryViewModel,
            onVideoClick = { video ->
                val folder = libraryViewModel.state.value.folders
                    .firstOrNull { folder -> folder.videos.any { it.id == video.id } }
                val videos = folder?.videos?.takeIf { it.isNotEmpty() } ?: listOf(video)
                val items = videos.map { item ->
                    PlaybackItem(
                        uri = item.uri,
                        title = item.title,
                        mediaId = item.id,
                        durationHintMs = item.durationMs,
                    )
                }
                val startIndex = items.indexOfFirst { it.mediaId == video.id }.coerceAtLeast(0)
                playerViewModel.open(items, startIndex)
                playerOpen = true
            },
        )
    }
}

private fun externalPlaybackItem(context: Context, uri: Uri): PlaybackItem {
    val title = queryDisplayName(context, uri)
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "Video"
    val mediaId = uri.lastPathSegment?.toLongOrNull() ?: uri.toString().hashCode().toLong()
    return PlaybackItem(
        uri = uri.toString(),
        title = title,
        mediaId = mediaId,
        durationHintMs = 0L,
    )
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    if (uri.scheme != "content") return null
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
    }.getOrNull()
}

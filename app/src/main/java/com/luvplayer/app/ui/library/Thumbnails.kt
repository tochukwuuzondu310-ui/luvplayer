package com.luvplayer.app.ui.library

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ThumbnailCache {
    private val cache = object : LruCache<String, ImageBitmap>(150) {}

    fun peek(uri: String): ImageBitmap? = cache.get(uri)

    suspend fun load(context: Context, uri: String, sizePx: Int): ImageBitmap? {
        cache.get(uri)?.let { return it }
        return withContext(Dispatchers.IO) {
            val bitmap = runCatching { decodeThumbnail(context, uri, sizePx) }.getOrNull()
                ?: return@withContext null
            bitmap.asImageBitmap().also { cache.put(uri, it) }
        }
    }

    private fun decodeThumbnail(context: Context, uri: String, sizePx: Int): Bitmap? {
        val parsed = Uri.parse(uri)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(parsed, Size(sizePx, sizePx), null)
        } else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, parsed)
                retriever.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                retriever.release()
            }
        }
    }
}

@Composable
fun rememberVideoThumbnail(uri: String, sizePx: Int): ImageBitmap? {
    val context = LocalContext.current
    val state by produceState<ImageBitmap?>(initialValue = ThumbnailCache.peek(uri), uri, sizePx) {
        if (value == null) {
            value = ThumbnailCache.load(context, uri, sizePx)
        }
    }
    return state
}

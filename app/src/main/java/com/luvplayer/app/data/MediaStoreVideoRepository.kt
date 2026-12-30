package com.luvplayer.app.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreVideoRepository(private val context: Context) : VideoRepository {

    override suspend fun loadVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                add(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

        context.contentResolver
            .query(collection, projection, null, null, sortOrder)
            ?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)

                val bucketCol =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                    } else {
                        -1
                    }
                val pathCol =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                    } else {
                        @Suppress("DEPRECATION")
                        cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                    }

                buildList(cursor.count) {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val folderName = when {
                            bucketCol >= 0 -> cursor.getString(bucketCol).orEmpty()
                            else -> {
                                val path = if (pathCol >= 0) cursor.getString(pathCol) else null
                                path?.let { File(it).parentFile?.name }.orEmpty()
                            }
                        }
                        add(
                            VideoItem(
                                id = id,
                                uri = ContentUris.withAppendedId(collection, id).toString(),
                                title = cursor.getString(nameCol) ?: "Untitled",
                                folderName = folderName,
                                durationMs = cursor.getLong(durationCol),
                                sizeBytes = cursor.getLong(sizeCol),
                                dateModifiedSeconds = cursor.getLong(modifiedCol),
                            ),
                        )
                    }
                }
            }
            ?: emptyList()
    }
}

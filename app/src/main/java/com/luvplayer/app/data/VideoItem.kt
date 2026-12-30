package com.luvplayer.app.data

data class VideoItem(
    val id: Long,
    val uri: String,
    val title: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModifiedSeconds: Long,
)

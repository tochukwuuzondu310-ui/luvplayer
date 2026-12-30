package com.luvplayer.app.data

interface VideoRepository {
    suspend fun loadVideos(): List<VideoItem>
}

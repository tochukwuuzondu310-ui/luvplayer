package com.luvplayer.app.data

enum class VideoSortOrder { NAME, DATE, DURATION, SIZE }

data class VideoFolder(
    val name: String,
    val videos: List<VideoItem>,
)

object VideoLibrary {
    const val UNKNOWN_FOLDER = "Other"

    fun filter(videos: List<VideoItem>, query: String): List<VideoItem> {
        val needle = query.trim()
        if (needle.isEmpty()) return videos
        return videos.filter { video ->
            video.title.contains(needle, ignoreCase = true) ||
                video.folderName.contains(needle, ignoreCase = true)
        }
    }

    fun sort(videos: List<VideoItem>, order: VideoSortOrder, ascending: Boolean): List<VideoItem> {
        val comparator: Comparator<VideoItem> = when (order) {
            VideoSortOrder.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            VideoSortOrder.DATE -> compareBy { it.dateModifiedSeconds }
            VideoSortOrder.DURATION -> compareBy { it.durationMs }
            VideoSortOrder.SIZE -> compareBy { it.sizeBytes }
        }
        val sorted = videos.sortedWith(comparator)
        return if (ascending) sorted else sorted.reversed()
    }

    fun groupByFolder(videos: List<VideoItem>): List<VideoFolder> {
        return videos
            .groupBy { it.folderName.ifBlank { UNKNOWN_FOLDER } }
            .map { (name, items) -> VideoFolder(name = name, videos = items) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun arrange(
        videos: List<VideoItem>,
        query: String,
        order: VideoSortOrder,
        ascending: Boolean,
    ): List<VideoFolder> = groupByFolder(sort(filter(videos, query), order, ascending))
}

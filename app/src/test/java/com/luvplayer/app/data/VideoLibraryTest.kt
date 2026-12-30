package com.luvplayer.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoLibraryTest {

    private fun video(
        id: Long,
        title: String,
        folder: String = "Movies",
        durationMs: Long = 60_000,
        sizeBytes: Long = 10_000,
        modified: Long = 100,
    ) = VideoItem(
        id = id,
        uri = "content://media/external/video/media/$id",
        title = title,
        folderName = folder,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        dateModifiedSeconds = modified,
    )

    private val videos = listOf(
        video(id = 1, title = "Beta.mp4", folder = "Movies", durationMs = 90_000, sizeBytes = 30, modified = 300),
        video(id = 2, title = "alpha.mkv", folder = "Clips", durationMs = 30_000, sizeBytes = 10, modified = 100),
        video(id = 3, title = "Gamma.avi", folder = "Movies", durationMs = 60_000, sizeBytes = 20, modified = 200),
        video(id = 4, title = "No folder", folder = "", durationMs = 60_000, sizeBytes = 20, modified = 250),
    )

    @Test
    fun filterMatchesTitleAndFolderIgnoringCase() {
        assertEquals(listOf(1L), VideoLibrary.filter(videos, "beta").map { it.id })
        assertEquals(listOf(2L), VideoLibrary.filter(videos, "CLIPS").map { it.id })
        assertEquals(videos, VideoLibrary.filter(videos, "   "))
        assertEquals(emptyList<VideoItem>(), VideoLibrary.filter(videos, "zzz"))
    }

    @Test
    fun sortByNameIsCaseInsensitive() {
        val sorted = VideoLibrary.sort(videos, VideoSortOrder.NAME, ascending = true)
        assertEquals(listOf("alpha.mkv", "Beta.mp4", "Gamma.avi", "No folder"), sorted.map { it.title })
    }

    @Test
    fun sortByDateDurationAndSize() {
        assertEquals(
            listOf(2L, 3L, 4L, 1L),
            VideoLibrary.sort(videos, VideoSortOrder.DATE, ascending = true).map { it.id },
        )
        assertEquals(
            listOf(2L, 3L, 4L, 1L),
            VideoLibrary.sort(videos, VideoSortOrder.SIZE, ascending = true).map { it.id },
        )
        val byDurationDesc = VideoLibrary.sort(videos, VideoSortOrder.DURATION, ascending = false)
        assertEquals(90_000, byDurationDesc.first().durationMs)
        assertEquals(30_000, byDurationDesc.last().durationMs)
    }

    @Test
    fun groupByFolderSortsFoldersAndKeepsItemOrder() {
        val sorted = VideoLibrary.sort(videos, VideoSortOrder.NAME, ascending = true)
        val folders = VideoLibrary.groupByFolder(sorted)
        assertEquals(listOf("Clips", "Movies", VideoLibrary.UNKNOWN_FOLDER), folders.map { it.name })
        assertEquals(listOf("Beta.mp4", "Gamma.avi"), folders[1].videos.map { it.title })
    }

    @Test
    fun arrangeCombinesFilterSortAndGroup() {
        val folders = VideoLibrary.arrange(
            videos = videos,
            query = "mo",
            order = VideoSortOrder.NAME,
            ascending = true,
        )
        assertEquals(listOf("Movies"), folders.map { it.name })
        assertEquals(listOf("Beta.mp4", "Gamma.avi"), folders.first().videos.map { it.title })
    }
}

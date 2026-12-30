package com.luvplayer.app.data

import android.Manifest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoPermissionsTest {

    @Test
    fun api26to32UsesReadExternalStorage() {
        assertArrayEquals(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), VideoPermissions.requiredPermissions(26))
        assertArrayEquals(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), VideoPermissions.requiredPermissions(32))
        assertEquals(
            PermissionState.GRANTED,
            VideoPermissions.evaluate(32) { it == Manifest.permission.READ_EXTERNAL_STORAGE },
        )
        assertEquals(PermissionState.DENIED, VideoPermissions.evaluate(32) { false })
    }

    @Test
    fun api33UsesReadMediaVideo() {
        assertArrayEquals(arrayOf(Manifest.permission.READ_MEDIA_VIDEO), VideoPermissions.requiredPermissions(33))
        assertEquals(
            PermissionState.GRANTED,
            VideoPermissions.evaluate(33) { it == Manifest.permission.READ_MEDIA_VIDEO },
        )
        assertEquals(PermissionState.DENIED, VideoPermissions.evaluate(33) { false })
    }

    @Test
    fun api34SupportsPartialAccess() {
        assertArrayEquals(
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
            VideoPermissions.requiredPermissions(34),
        )
        assertEquals(
            PermissionState.GRANTED,
            VideoPermissions.evaluate(34) {
                it == Manifest.permission.READ_MEDIA_VIDEO ||
                    it == Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            },
        )
        assertEquals(
            PermissionState.PARTIAL,
            VideoPermissions.evaluate(34) { it == Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED },
        )
        assertEquals(PermissionState.DENIED, VideoPermissions.evaluate(34) { false })
    }
}

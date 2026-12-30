package com.luvplayer.app.data

import android.Manifest
import android.os.Build

enum class PermissionState { UNKNOWN, GRANTED, PARTIAL, DENIED }

object VideoPermissions {
    fun requiredPermissions(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> = when {
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        sdkInt >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
    }

    fun evaluate(sdkInt: Int, isGranted: (String) -> Boolean): PermissionState = when {
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> when {
            isGranted(Manifest.permission.READ_MEDIA_VIDEO) -> PermissionState.GRANTED
            isGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> PermissionState.PARTIAL
            else -> PermissionState.DENIED
        }
        sdkInt >= Build.VERSION_CODES.TIRAMISU ->
            if (isGranted(Manifest.permission.READ_MEDIA_VIDEO)) PermissionState.GRANTED else PermissionState.DENIED
        else ->
            if (isGranted(Manifest.permission.READ_EXTERNAL_STORAGE)) PermissionState.GRANTED else PermissionState.DENIED
    }
}

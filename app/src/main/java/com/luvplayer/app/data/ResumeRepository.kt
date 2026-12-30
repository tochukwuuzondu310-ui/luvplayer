package com.luvplayer.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ResumeRepository(context: Context) {
    private val dao = LuvDatabase.get(context).resumeDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun get(mediaId: Long): ResumeEntity? = dao.get(mediaId)

    fun saveAsync(mediaId: Long, positionMs: Long, durationMs: Long) {
        scope.launch {
            runCatching {
                dao.upsert(
                    ResumeEntity(
                        mediaId = mediaId,
                        positionMs = positionMs.coerceAtLeast(0L),
                        durationMs = durationMs.coerceAtLeast(0L),
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }
}

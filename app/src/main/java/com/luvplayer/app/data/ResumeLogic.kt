package com.luvplayer.app.data

data class ResumeDecision(
    val positionMs: Long,
    val shouldResume: Boolean,
)

object ResumeLogic {
    const val MIN_RESUME_MS = 5_000L
    const val END_TOLERANCE_MS = 10_000L

    fun decide(savedPositionMs: Long?, durationMs: Long): ResumeDecision {
        if (savedPositionMs == null || savedPositionMs < MIN_RESUME_MS) {
            return ResumeDecision(positionMs = 0L, shouldResume = false)
        }
        if (durationMs > 0) {
            if (savedPositionMs >= durationMs - END_TOLERANCE_MS) {
                return ResumeDecision(positionMs = 0L, shouldResume = false)
            }
            return ResumeDecision(positionMs = savedPositionMs.coerceAtMost(durationMs), shouldResume = true)
        }
        return ResumeDecision(positionMs = savedPositionMs, shouldResume = true)
    }

    fun positionToSave(positionMs: Long, durationMs: Long): Long {
        if (positionMs < MIN_RESUME_MS) return 0L
        if (durationMs > 0 && positionMs >= durationMs - END_TOLERANCE_MS) return 0L
        return positionMs
    }

    fun progressFraction(positionMs: Long, durationMs: Long): Float =
        if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

package com.luvplayer.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeLogicTest {

    @Test
    fun noSavedPositionStartsFromBeginning() {
        val decision = ResumeLogic.decide(savedPositionMs = null, durationMs = 600_000)
        assertFalse(decision.shouldResume)
        assertEquals(0L, decision.positionMs)
    }

    @Test
    fun shortSavedPositionIsIgnored() {
        val decision = ResumeLogic.decide(savedPositionMs = 4_999, durationMs = 600_000)
        assertFalse(decision.shouldResume)
        assertEquals(0L, decision.positionMs)
        val atThreshold = ResumeLogic.decide(savedPositionMs = 5_000, durationMs = 600_000)
        assertTrue(atThreshold.shouldResume)
        assertEquals(5_000L, atThreshold.positionMs)
    }

    @Test
    fun middlePositionResumes() {
        val decision = ResumeLogic.decide(savedPositionMs = 120_000, durationMs = 600_000)
        assertTrue(decision.shouldResume)
        assertEquals(120_000L, decision.positionMs)
    }

    @Test
    fun positionNearEndStartsOver() {
        val nearEnd = ResumeLogic.decide(savedPositionMs = 590_000, durationMs = 600_000)
        assertFalse(nearEnd.shouldResume)
        assertEquals(0L, nearEnd.positionMs)

        val justBeforeTolerance = ResumeLogic.decide(savedPositionMs = 589_999, durationMs = 600_000)
        assertTrue(justBeforeTolerance.shouldResume)
        assertEquals(589_999L, justBeforeTolerance.positionMs)

        val atTolerance = ResumeLogic.decide(savedPositionMs = 590_000, durationMs = 600_000)
        assertFalse(atTolerance.shouldResume)
        assertEquals(0L, atTolerance.positionMs)
    }

    @Test
    fun unknownDurationStillResumesSavedPosition() {
        val decision = ResumeLogic.decide(savedPositionMs = 30_000, durationMs = 0)
        assertTrue(decision.shouldResume)
        assertEquals(30_000L, decision.positionMs)
    }

    @Test
    fun savedPositionBeyondDurationIsClamped() {
        val decision = ResumeLogic.decide(savedPositionMs = 1_500_000, durationMs = 600_000)
        assertFalse(decision.shouldResume)
        assertEquals(0L, decision.positionMs)
    }

    @Test
    fun positionToSaveClearsShortAndFinishedPositions() {
        assertEquals(0L, ResumeLogic.positionToSave(positionMs = 1_000, durationMs = 600_000))
        assertEquals(0L, ResumeLogic.positionToSave(positionMs = 595_000, durationMs = 600_000))
        assertEquals(120_000L, ResumeLogic.positionToSave(positionMs = 120_000, durationMs = 600_000))
        assertEquals(120_000L, ResumeLogic.positionToSave(positionMs = 120_000, durationMs = 0))
        assertEquals(0L, ResumeLogic.positionToSave(positionMs = 1_000, durationMs = 0))
    }

    @Test
    fun progressFractionIsClamped() {
        assertEquals(0.5f, ResumeLogic.progressFraction(300_000, 600_000))
        assertEquals(0f, ResumeLogic.progressFraction(10_000, 0))
        assertEquals(1f, ResumeLogic.progressFraction(700_000, 600_000))
    }
}

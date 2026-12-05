package com.example.detectorcelular.sensors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepTrackerTest {
    @Test
    fun shortBurstIsNotRecentMovement() {
        val tracker = StepTracker()
        for (i in 0..4) tracker.addStep(i * 200L)

        val status = tracker.status(1_000L)

        assertFalse(status.recentMovement)
        assertEquals(5, status.stepsInWindow)
    }

    @Test
    fun sixStepsWithinWindowAreRecentMovement() {
        val tracker = StepTracker()
        for (i in 0..5) tracker.addStep(i * 1_000L)

        val status = tracker.status(6_000L)

        assertTrue(status.recentMovement)
        assertEquals(6, status.stepsInWindow)
        assertEquals(1.0, status.cadenceStepsPerSecond, 0.001)
    }

    @Test
    fun slowStepsStillCountAsRecentMovement() {
        val tracker = StepTracker()
        for (i in 0..5) tracker.addStep(i * 2_000L)

        val status = tracker.status(11_000L)

        assertTrue(status.recentMovement)
        assertEquals(6, status.totalSteps)
    }

    @Test
    fun staleLastStepIsNotRecentMovement() {
        val tracker = StepTracker()
        for (i in 0..11) tracker.addStep(i * 1_000L)

        val status = tracker.status(14_001L)

        assertFalse(status.recentMovement)
        assertEquals(12, status.stepsInWindow)
    }

    @Test
    fun oldStepsExpireFromWindowButTotalIsKept() {
        val tracker = StepTracker()
        for (i in 0..2) tracker.addStep(i * 1_000L)

        val status = tracker.status(17_001L)

        assertEquals(0, status.stepsInWindow)
        assertEquals(3, status.totalSteps)
        assertFalse(status.recentMovement)
    }

    @Test
    fun diagnosticReasonShowsEveryFailedCondition() {
        val tracker = StepTracker()
        tracker.addStep(0L)
        tracker.addStep(4_000L)

        val status = tracker.status(8_000L)

        assertFalse(status.recentMovement)
        assertTrue(status.sustainedReason.contains("pasos en 15 s: 2/6"))
        assertTrue(status.sustainedReason.contains("último paso hace 4000 ms > 3000 ms"))
    }

    @Test
    fun diagnosticReportsSequenceResetAndObservedGap() {
        val tracker = StepTracker()
        tracker.addStep(0L)
        tracker.addStep(1_000L)
        tracker.addStep(5_000L)

        val status = tracker.status(6_000L)

        assertEquals(4_000L, status.sequenceResetGapMs)
        assertEquals(1, status.sequenceSteps)
        assertEquals(1_000L, status.msSinceLastStep)
        assertEquals(3_000L, status.maxGapAllowedMs)
        assertNull(status.observedMaxGapMs)
    }
}

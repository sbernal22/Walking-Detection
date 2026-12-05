package com.example.detectorcelular.sensors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccelerometerStepDetectorTest {
    @Test
    fun quietStartWithGravityMagnitudeDoesNotCount() {
        val logs = mutableListOf<String>()
        var steps = 0
        val detector = AccelerometerStepDetector(
            onStep = { steps++ },
            onLog = { logs.add(it) },
        )

        feed(detector, endMs = 3_000L)

        assertEquals(0, steps)
        assertFalse(logs.any { it.startsWith("picoAceptado") })
    }

    @Test
    fun regularPeaksAreCountedAndLoggedOncePerSecond() {
        val logs = mutableListOf<String>()
        var steps = 0
        val detector = AccelerometerStepDetector(
            onStep = { steps++ },
            onLog = { logs.add(it) },
        )

        feed(detector, endMs = 9_000L, pulseStarts = pulses(200L, 14, 600L))

        assertTrue(steps >= 12)
        assertEquals(steps, logs.count { it.startsWith("picoAceptado") })
        assertTrue(logs.count { it.startsWith("maxFiltrada") } in 5..10)
    }

    @Test
    fun doublePeaksWithinMinimumIntervalCountOnce() {
        var steps = 0
        val candidates = mutableListOf<CandidateInfo>()
        val detector = AccelerometerStepDetector(
            onStep = { steps++ },
            onCandidate = { candidates.add(it) },
        )

        feed(detector, endMs = 2_000L, pulseStarts = listOf(200L, 420L, 1_200L))

        assertEquals(2, steps)
        assertEquals(1, detector.rejectedCandidateCount)
        val rejected = candidates.first { it.reason == "minInterval" }
        assertTrue(rejected.lastPeakUpdated)
        assertTrue(rejected.intervalMs!! < 250L)
    }

    @Test
    fun pauseAndResumeKeepsTotalAndRestoresSustained() {
        val tracker = StepTracker()
        val detector = AccelerometerStepDetector(onStep = { tracker.addStep(it / 1_000_000L) })

        feed(detector, endMs = 8_200L, pulseStarts = pulses(200L, 14, 600L))
        val beforePause = tracker.status(8_200L)
        val duringPause = tracker.status(12_200L)
        feed(detector, startMs = 8_201L, endMs = 20_200L, pulseStarts = pulses(12_200L, 14, 600L))
        val afterResume = tracker.status(20_200L)

        assertTrue(beforePause.sustained)
        assertFalse(duringPause.sustained)
        assertTrue(afterResume.sustained)
        assertTrue(afterResume.totalSteps > duringPause.totalSteps)
    }

    private fun pulses(firstMs: Long, count: Int, intervalMs: Long): List<Long> =
        (0 until count).map { firstMs + it * intervalMs }

    private fun feed(
        detector: AccelerometerStepDetector,
        startMs: Long = 0L,
        endMs: Long,
        pulseStarts: List<Long> = emptyList(),
    ) {
        var timeMs = startMs
        while (timeMs <= endMs) {
            val inPulse = pulseStarts.any { timeMs >= it && timeMs < it + 120L }
            val magnitude = if (inPulse) 13.0f else 9.8f
            detector.onSample(timeMs * 1_000_000L, 0f, 0f, magnitude)
            timeMs += 20L
        }
    }
}

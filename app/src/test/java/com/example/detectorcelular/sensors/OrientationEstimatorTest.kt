package com.example.detectorcelular.sensors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class OrientationEstimatorTest {
    @Test
    fun flatPhoneIsZeroDegreesAndOutOfRange() {
        val estimator = OrientationEstimator()

        val status = feed(estimator, degrees = 0.0, samples = 10)

        assertEquals(0.0, status.tiltDegrees, 0.01)
        assertFalse(status.inRange)
        assertFalse(status.ok)
    }

    @Test
    fun verticalPhoneIsNinetyDegreesAndOutOfRange() {
        val estimator = OrientationEstimator()

        val status = feed(estimator, degrees = 90.0, samples = 10)

        assertEquals(90.0, status.tiltDegrees, 0.01)
        assertFalse(status.inRange)
    }

    @Test
    fun tiltedPhoneInRangeAndStable() {
        val estimator = OrientationEstimator()

        val status = feed(estimator, degrees = 45.0, samples = 10)

        assertEquals(45.0, status.tiltDegrees, 0.01)
        assertTrue(status.stable)
        assertTrue(status.inRange)
        assertTrue(status.ok)
    }

    private fun feed(estimator: OrientationEstimator, degrees: Double, samples: Int): OrientationStatus {
        val radians = Math.toRadians(degrees)
        var status = OrientationStatus()
        for (index in 0 until samples) {
            status = estimator.onSample(
                index * 20L * 1_000_000L,
                (9.8 * sin(radians)).toFloat(),
                0f,
                (9.8 * cos(radians)).toFloat(),
            )
        }
        return status
    }
}

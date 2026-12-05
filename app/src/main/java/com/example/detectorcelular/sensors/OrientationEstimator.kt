package com.example.detectorcelular.sensors

import com.example.detectorcelular.detection.DetectionConfig
import kotlin.math.acos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class OrientationStatus(
    val source: String = "ACCELEROMETER",
    val tiltDegrees: Double = 0.0,
    val spreadDegrees: Double = 0.0,
    val stable: Boolean = false,
    val inRange: Boolean = false,
    val ok: Boolean = false,
)

class OrientationEstimator(
    private val alpha: Double = DetectionConfig.gravityLowPassAlpha,
    private val stabilityWindowMs: Long = DetectionConfig.orientationStabilityWindowMs,
    private val maxSpreadDegrees: Double = DetectionConfig.orientationMaxTiltSpreadDegrees,
    private val minDegrees: Double = DetectionConfig.orientationMinDegrees,
    private val maxDegrees: Double = DetectionConfig.orientationMaxDegrees,
) {
    private var gravityX = 0.0
    private var gravityY = 0.0
    private var gravityZ = 0.0
    private var initialized = false
    private val tilts = ArrayDeque<Pair<Long, Double>>()

    fun reset() {
        gravityX = 0.0
        gravityY = 0.0
        gravityZ = 0.0
        initialized = false
        tilts.clear()
    }

    fun onSample(timestampNs: Long, x: Float, y: Float, z: Float): OrientationStatus {
        if (!initialized) {
            gravityX = x.toDouble()
            gravityY = y.toDouble()
            gravityZ = z.toDouble()
            initialized = true
        } else {
            gravityX = alpha * gravityX + (1.0 - alpha) * x
            gravityY = alpha * gravityY + (1.0 - alpha) * y
            gravityZ = alpha * gravityZ + (1.0 - alpha) * z
        }

        val norm = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
        val tilt = if (norm < 1e-6) {
            0.0
        } else {
            val cosine = (gravityZ / norm).coerceIn(-1.0, 1.0)
            Math.toDegrees(acos(cosine))
        }

        val timeMs = timestampNs / 1_000_000L
        tilts.addLast(timeMs to tilt)
        while (tilts.isNotEmpty() && timeMs - tilts.first().first > stabilityWindowMs) {
            tilts.removeFirst()
        }

        var spread = 0.0
        if (tilts.size >= 2) {
            var minTilt = Double.MAX_VALUE
            var maxTilt = Double.MIN_VALUE
            for (entry in tilts) {
                minTilt = min(minTilt, entry.second)
                maxTilt = max(maxTilt, entry.second)
            }
            spread = maxTilt - minTilt
        }
        val stable = tilts.size >= 5 && spread <= maxSpreadDegrees
        val inRange = tilt >= minDegrees && tilt <= maxDegrees
        return OrientationStatus(
            tiltDegrees = tilt,
            spreadDegrees = spread,
            stable = stable,
            inRange = inRange,
            ok = stable && inRange,
        )
    }
}

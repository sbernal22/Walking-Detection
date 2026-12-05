package com.example.detectorcelular.sensors

import com.example.detectorcelular.detection.DetectionConfig
import java.util.Locale
import kotlin.math.max
import kotlin.math.sqrt

data class CandidateInfo(
    val timestampMs: Long,
    val value: Double,
    val accepted: Boolean,
    val reason: String,
    val intervalMs: Long?,
    val lastPeakUpdated: Boolean,
)

class AccelerometerStepDetector(
    private val threshold: Double = DetectionConfig.stepPeakThreshold,
    private val minIntervalMs: Long = DetectionConfig.stepPeakMinIntervalMs,
    private val windowSize: Int = DetectionConfig.stepPeakSmoothingWindow,
    private val tauMs: Double = DetectionConfig.stepGravityTauMs,
    private val hysteresis: Double = DetectionConfig.stepPeakHysteresisRatio,
    private val onStep: (timestampNs: Long) -> Unit,
    private val onLog: (message: String) -> Unit = {},
    private val onCandidate: (candidate: CandidateInfo) -> Unit = {},
) {
    private val smoothed = ArrayDeque<Double>()
    private var lastSampleTimeMs: Long? = null
    private var previousTimeMs = 0L
    private var previousTimestampNs = 0L
    private var previousMagnitude: Double? = null
    private var highPassed = 0.0
    private var previousSmoothed = 0.0
    private var armed = false
    private var lastPeakTimeMs: Long? = null
    private var logWindowStartMs: Long? = null
    private var maxInWindow = 0.0
    private var rejectedByMinInterval = 0
    private var lastCandidate: CandidateInfo? = null

    val rejectedCandidateCount: Int get() = rejectedByMinInterval
    val lastCandidateInfo: CandidateInfo? get() = lastCandidate

    fun reset() {
        smoothed.clear()
        lastSampleTimeMs = null
        previousTimeMs = 0L
        previousTimestampNs = 0L
        previousMagnitude = null
        highPassed = 0.0
        previousSmoothed = 0.0
        armed = false
        lastPeakTimeMs = null
        logWindowStartMs = null
        maxInWindow = 0.0
        rejectedByMinInterval = 0
        lastCandidate = null
    }

    fun onSample(timestampNs: Long, x: Float, y: Float, z: Float) {
        val timeMs = timestampNs / 1_000_000L
        val magnitude = sqrt(x.toDouble() * x + y.toDouble() * y + z.toDouble() * z)
        val lastTime = lastSampleTimeMs
        if (lastTime == null || previousMagnitude == null) {
            previousMagnitude = magnitude
            lastSampleTimeMs = timeMs
            previousTimeMs = timeMs
            previousTimestampNs = timestampNs
            smoothed.addLast(0.0)
            previousSmoothed = 0.0
            logWindowStartMs = timeMs
            maxInWindow = 0.0
            return
        }

        val dtMs = max(1L, timeMs - lastTime)
        val alpha = tauMs / (tauMs + dtMs)
        highPassed = alpha * (highPassed + magnitude - previousMagnitude!!)
        previousMagnitude = magnitude
        lastSampleTimeMs = timeMs

        smoothed.addLast(highPassed)
        if (smoothed.size > windowSize) smoothed.removeFirst()
        val value = smoothed.sum() / smoothed.size

        val windowStart = logWindowStartMs ?: timeMs.also { logWindowStartMs = it }
        maxInWindow = max(maxInWindow, value)
        if (timeMs - windowStart >= 1_000L) {
            onLog("maxFiltrada=${format(maxInWindow)} m/s2 en ${timeMs - windowStart} ms")
            logWindowStartMs = timeMs
            maxInWindow = value
        }

        if (armed && value < previousSmoothed && previousSmoothed >= threshold) {
            val lastPeak = lastPeakTimeMs
            val intervalMs = if (lastPeak == null) null else previousTimeMs - lastPeak
            val accepted = lastPeak == null || previousTimeMs - lastPeak >= minIntervalMs
            val candidate = CandidateInfo(
                timestampMs = previousTimeMs,
                value = previousSmoothed,
                accepted = accepted,
                reason = if (accepted) "ok" else "minInterval",
                intervalMs = intervalMs,
                lastPeakUpdated = true,
            )
            lastCandidate = candidate
            onCandidate(candidate)
            if (!accepted) rejectedByMinInterval++
            if (accepted) {
                onStep(previousTimestampNs)
                onLog("picoAceptado t=${previousTimeMs} ms valor=${format(previousSmoothed)} m/s2")
            }
            armed = false
            lastPeakTimeMs = previousTimeMs
        }
        if (value < threshold * hysteresis) armed = true

        previousSmoothed = value
        previousTimeMs = timeMs
        previousTimestampNs = timestampNs
    }

    private fun format(value: Double): String = String.format(Locale.US, "%.3f", value)
}

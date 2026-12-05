package com.example.detectorcelular.sensors

import com.example.detectorcelular.detection.DetectionConfig
import com.example.detectorcelular.detection.StepStatus
import java.util.Locale

class StepTracker(
    private val windowMs: Long = DetectionConfig.stepWindowMs,
    private val minStepsInWindow: Int = DetectionConfig.recentMovementMinSteps,
    private val maxAgeMs: Long = DetectionConfig.recentMovementMaxAgeMs,
    private val legacyMaxGapMs: Long = DetectionConfig.maxStepGapMs,
) {
    private val windowSteps = ArrayDeque<Long>()
    private val sequenceSteps = ArrayDeque<Long>()
    private var totalSteps = 0
    private var lastResetGapMs: Long? = null

    fun addStep(timestampMs: Long) {
        if (sequenceSteps.isNotEmpty() && timestampMs - sequenceSteps.last() > legacyMaxGapMs) {
            lastResetGapMs = timestampMs - sequenceSteps.last()
            sequenceSteps.clear()
        }
        windowSteps.addLast(timestampMs)
        sequenceSteps.addLast(timestampMs)
        totalSteps++
    }

    fun status(nowMs: Long): StepStatus {
        val cutoff = nowMs - windowMs
        while (windowSteps.isNotEmpty() && windowSteps.first() <= cutoff) {
            windowSteps.removeFirst()
        }
        while (sequenceSteps.isNotEmpty() && sequenceSteps.first() <= cutoff) {
            sequenceSteps.removeFirst()
        }

        val windowCount = windowSteps.size
        val msSinceLastStep = windowSteps.lastOrNull()?.let { nowMs - it }
        val cadence = if (windowCount >= 2) {
            (windowCount - 1) * 1_000.0 / (windowSteps.last() - windowSteps.first())
        } else {
            0.0
        }
        val recentMovement = windowCount >= minStepsInWindow &&
            msSinceLastStep != null &&
            msSinceLastStep >= 0L &&
            msSinceLastStep <= maxAgeMs

        var observedMaxGapMs: Long? = null
        for (index in 1 until sequenceSteps.size) {
            val gap = sequenceSteps[index] - sequenceSteps[index - 1]
            if (observedMaxGapMs == null || gap > observedMaxGapMs!!) observedMaxGapMs = gap
        }

        val reasons = mutableListOf<String>()
        if (windowCount < minStepsInWindow) {
            reasons.add("pasos en ${windowMs / 1_000} s: $windowCount/$minStepsInWindow")
        }
        if (msSinceLastStep == null) {
            reasons.add("sin pasos")
        } else {
            if (msSinceLastStep > maxAgeMs) {
                reasons.add("último paso hace $msSinceLastStep ms > $maxAgeMs ms")
            }
            if (msSinceLastStep < 0L) {
                reasons.add("delta negativo $msSinceLastStep ms: revisar base de tiempo")
            }
        }
        if (cadence < DetectionConfig.minCadenceStepsPerSecond) {
            reasons.add("cadencia ${format(cadence)} < ${format(DetectionConfig.minCadenceStepsPerSecond)} pasos/s (informativa)")
        }
        val reason = if (recentMovement) {
            ""
        } else {
            reasons.ifEmpty { mutableListOf("condición no determinada") }.joinToString(" | ")
        }

        return StepStatus(
            totalSteps = totalSteps,
            stepsInWindow = windowCount,
            cadenceStepsPerSecond = cadence,
            recentMovement = recentMovement,
            sustained = recentMovement,
            sequenceSteps = sequenceSteps.size,
            msSinceLastStep = msSinceLastStep,
            maxGapAllowedMs = maxAgeMs,
            observedMaxGapMs = observedMaxGapMs,
            sequenceResetGapMs = lastResetGapMs,
            sustainedReason = reason,
        )
    }

    private fun format(value: Double): String = String.format(Locale.US, "%.2f", value)
}

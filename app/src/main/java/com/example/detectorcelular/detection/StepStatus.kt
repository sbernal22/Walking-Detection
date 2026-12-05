package com.example.detectorcelular.detection

enum class StepSource {
    NONE,
    STEP_DETECTOR,
    ACCELEROMETER,
}

data class StepStatus(
    val totalSteps: Int = 0,
    val stepsInWindow: Int = 0,
    val cadenceStepsPerSecond: Double = 0.0,
    val recentMovement: Boolean = false,
    val sustained: Boolean = false,
    val source: StepSource = StepSource.NONE,
    val registrationOk: Boolean = false,
    val message: String = "",
    val sequenceSteps: Int = 0,
    val msSinceLastStep: Long? = null,
    val maxGapAllowedMs: Long = 0L,
    val observedMaxGapMs: Long? = null,
    val sequenceResetGapMs: Long? = null,
    val rejectedCandidates: Int = 0,
    val lastCandidateInfo: String = "",
    val sustainedReason: String = "",
)

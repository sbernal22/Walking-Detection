package com.example.detectorcelular.detection

data class DetectionState(
    val serviceRunning: Boolean = false,
    val cameraTest: CameraTestStatus = CameraTestStatus.Idle,
    val steps: StepStatus = StepStatus(),
    val cascade: CascadeStatus = CascadeStatus(),
)

sealed interface CameraTestStatus {
    data object Idle : CameraTestStatus
    data class Waiting(val secondsLeft: Int) : CameraTestStatus
    data object Capturing : CameraTestStatus
    data class Result(
        val capturedAt: String,
        val lifecycleState: String,
        val valid: Boolean,
        val detail: String,
    ) : CameraTestStatus
    data class Error(val message: String) : CameraTestStatus
}

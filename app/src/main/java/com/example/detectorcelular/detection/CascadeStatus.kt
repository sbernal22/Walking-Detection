package com.example.detectorcelular.detection

data class CascadeStatus(
    val screenOn: Boolean = false,
    val recentMovement: Boolean = false,
    val orientationSource: String = "ACCELEROMETER",
    val tiltDegrees: Double = 0.0,
    val tiltSpreadDegrees: Double = 0.0,
    val orientationStable: Boolean = false,
    val orientationInRange: Boolean = false,
    val orientationOk: Boolean = false,
    val faceChecked: Boolean = false,
    val faceOk: Boolean = false,
    val faceDetail: String = "",
    val faceError: String = "",
    val lastAlertAt: String = "",
)

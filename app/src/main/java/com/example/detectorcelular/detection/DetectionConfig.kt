package com.example.detectorcelular.detection

object DetectionConfig {
    const val cameraTestDelayMs = 10_000L

    const val stepWindowMs = 15_000L
    const val recentMovementMinSteps = 6
    const val recentMovementMaxAgeMs = 3_000L
    const val minStepsInWindow = 12
    const val minCadenceStepsPerSecond = 0.8
    const val maxStepGapMs = 2_000L

    const val alertCooldownMs = 10_000L
    const val postCameraWaitMs = 3_000L

    const val orientationMinDegrees = 20.0
    const val orientationMaxDegrees = 60.0
    const val gravityLowPassAlpha = 0.8
    const val orientationStabilityWindowMs = 1_000L
    const val orientationMaxTiltSpreadDegrees = 15.0
    const val gyroMeanMaxRadPerSec = 0.20
    const val gyroStdDevMaxRadPerSec = 0.10

    const val accelerometerSamplingPeriodUs = 20_000L
    const val stepGravityTauMs = 500.0
    const val stepPeakSmoothingWindow = 5
    const val stepPeakThreshold = 1.2
    const val stepPeakHysteresisRatio = 0.5
    const val stepPeakMinIntervalMs = 250L

    const val sensorSamplingPeriodUs = 50_000
    const val sensorMaxReportLatencyUs = 200_000

    const val faceYawMaxDegrees = 30.0
    const val facePitchMinDegrees = -15.0
    const val facePitchMaxDegrees = 25.0
    const val faceRollMaxDegrees = 30.0
    const val eyeOpenMinProbability = 0.5f
    const val faceDetectionTimeoutMs = 2_000L

    // TODO(evaluación): el CSV debe incluir ID de intento y "caminando y mirando: sí/no".
}

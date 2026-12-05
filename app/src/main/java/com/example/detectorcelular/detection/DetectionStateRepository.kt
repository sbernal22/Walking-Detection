package com.example.detectorcelular.detection

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object DetectionStateRepository {
    private val _state = MutableStateFlow(DetectionState())
    val state: StateFlow<DetectionState> = _state.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _state.update { it.copy(serviceRunning = running) }
    }

    fun setCameraTest(status: CameraTestStatus) {
        _state.update { it.copy(cameraTest = status) }
    }

    fun setSteps(status: StepStatus) {
        _state.update { it.copy(steps = status) }
    }

    fun resetSteps() {
        _state.update { it.copy(steps = StepStatus()) }
    }

    fun setCascade(status: CascadeStatus) {
        _state.update { it.copy(cascade = status) }
    }

    fun resetCascade() {
        _state.update { it.copy(cascade = CascadeStatus()) }
    }
}

package com.example.detectorcelular.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.detectorcelular.detection.DetectionConfig
import com.example.detectorcelular.detection.StepSource
import com.example.detectorcelular.detection.StepStatus
import java.util.Locale

class StepSensorMonitor(
    private val context: Context,
    private val tracker: StepTracker,
    private val onStatus: (StepStatus) -> Unit,
    private val onAccelerometerSample: (timestampNs: Long, x: Float, y: Float, z: Float) -> Unit = { _, _, _, _ -> },
) {
    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val registrations = mutableListOf<Pair<Sensor, SensorEventListener>>()
    private var source = StepSource.NONE
    private var registrationOk = false
    private var message = ""
    private var peakDetector: AccelerometerStepDetector? = null

    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            tracker.addStep(event.timestamp / 1_000_000L)
            publish()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val accelerometerListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            onAccelerometerSample(event.timestamp, event.values[0], event.values[1], event.values[2])
            peakDetector?.onSample(event.timestamp, event.values[0], event.values[1], event.values[2])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start(): Boolean {
        stop()
        val manager = sensorManager
        if (manager == null) {
            message = "SensorManager no disponible"
            Log.e(TAG, message)
            return false
        }

        val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            message = "TYPE_ACCELEROMETER no disponible"
            Log.e(TAG, message)
            return false
        }

        peakDetector = AccelerometerStepDetector(
            onStep = { timestampNs ->
                tracker.addStep(timestampNs / 1_000_000L)
                publish()
            },
            onLog = { Log.i(PEAK_TAG, it) },
            onCandidate = { candidate ->
                Log.i(
                    PEAK_TAG,
                    "candidato t=${candidate.timestampMs} ms valor=${format(candidate.value)} m/s2 " +
                        "aceptado=${candidate.accepted} motivo=${candidate.reason} " +
                        "intervalo=${candidate.intervalMs} ms ultimoPicoActualizado=${candidate.lastPeakUpdated}",
                )
            },
        )
        peakDetector?.reset()
        val period = DetectionConfig.accelerometerSamplingPeriodUs.toInt()
        if (!register(manager, accelerometer, accelerometerListener, period)) {
            message = "registerListener(TYPE_ACCELEROMETER) devolvió false"
            registrationOk = false
            peakDetector = null
            Log.e(TAG, message)
            return false
        }

        val detectorSensor = manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

        if (detectorSensor != null && permissionOk &&
            register(manager, detectorSensor, stepListener, SensorManager.SENSOR_DELAY_NORMAL)
        ) {
            source = StepSource.STEP_DETECTOR
            registrationOk = true
            message = "Pasos: TYPE_STEP_DETECTOR; orientación: TYPE_ACCELEROMETER"
            peakDetector = null
            Log.i(TAG, message)
            return true
        }

        source = StepSource.ACCELEROMETER
        registrationOk = true
        message = if (detectorSensor == null) {
            "TYPE_STEP_DETECTOR no disponible; pasos y orientación comparten TYPE_ACCELEROMETER"
        } else {
            "TYPE_STEP_DETECTOR no usable; pasos y orientación comparten TYPE_ACCELEROMETER"
        }
        Log.i(TAG, message)
        return true
    }

    fun status(nowMs: Long): StepStatus = tracker.status(nowMs).copy(
        source = source,
        registrationOk = registrationOk,
        message = message,
        rejectedCandidates = peakDetector?.rejectedCandidateCount ?: 0,
        lastCandidateInfo = peakDetector?.lastCandidateInfo?.let { candidate ->
            "t=${candidate.timestampMs} ms valor=${format(candidate.value)} " +
                "aceptado=${candidate.accepted} motivo=${candidate.reason} " +
                "intervalo=${candidate.intervalMs} ms"
        } ?: "",
    )

    fun stop() {
        registrations.forEach { (sensor, listener) -> sensorManager?.unregisterListener(listener, sensor) }
        registrations.clear()
        peakDetector = null
        source = StepSource.NONE
        registrationOk = false
        message = ""
    }

    private fun register(
        manager: SensorManager,
        sensor: Sensor,
        listener: SensorEventListener,
        periodUs: Int,
    ): Boolean {
        val ok = try {
            manager.registerListener(listener, sensor, periodUs, 0)
        } catch (error: Exception) {
            Log.e(TAG, "registerListener falló para ${sensor.name}", error)
            false
        }
        if (ok) registrations.add(sensor to listener)
        return ok
    }

    private fun publish() {
        onStatus(status(SystemClock.elapsedRealtime()))
    }

    private fun format(value: Double): String = String.format(Locale.US, "%.3f", value)

    companion object {
        private const val TAG = "StepSensorMonitor"
        private const val PEAK_TAG = "AccelerometerStepDetector"
    }
}

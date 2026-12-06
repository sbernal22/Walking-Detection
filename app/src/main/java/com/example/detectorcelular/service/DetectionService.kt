package com.example.detectorcelular.service

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.detectorcelular.camera.CameraFrameCapture
import com.example.detectorcelular.camera.FaceChecker
import com.example.detectorcelular.detection.CameraTestStatus
import com.example.detectorcelular.detection.CascadeStatus
import com.example.detectorcelular.detection.DetectionConfig
import com.example.detectorcelular.detection.DetectionStateRepository
import com.example.detectorcelular.notifications.AppNotifications
import com.example.detectorcelular.sensors.OrientationEstimator
import com.example.detectorcelular.sensors.OrientationStatus
import com.example.detectorcelular.sensors.StepSensorMonitor
import com.example.detectorcelular.sensors.StepTracker
import com.example.detectorcelular.stats.StatsStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetectionService : LifecycleService() {
    private var cameraTestRunning = false
    private var stepMonitor: StepSensorMonitor? = null
    private var stepJob: Job? = null
    private var cascadeJob: Job? = null
    private var notificationJob: Job? = null
    private val orientation = OrientationEstimator()
    private var orientationStatus = OrientationStatus()
    private var faceChecker: FaceChecker? = null
    private var cameraBusy = false
    private var lastCameraUseMs = 0L
    private var lastWalkingSampleMs = 0L
    private var lastAlertMs = 0L
    private var lastFaceChecked = false
    private var lastFaceOk = false
    private var lastFaceDetail = ""
    private var lastFaceError = ""
    private var lastAlertAtText = ""

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RUN_CAMERA_TEST -> {
                showForegroundNotification()
                startCameraTest()
            }
            else -> {
                showForegroundNotification()
                startStepMonitoring()
            }
        }
        return START_STICKY
    }

    private fun startStepMonitoring() {
        stopStepMonitoring()
        orientation.reset()
        orientationStatus = OrientationStatus()
        faceChecker = FaceChecker()
        val tracker = StepTracker()
        val monitor = StepSensorMonitor(
            context = this,
            tracker = tracker,
            onStatus = { status -> DetectionStateRepository.setSteps(status) },
            onAccelerometerSample = { timestampNs, x, y, z ->
                orientationStatus = orientation.onSample(timestampNs, x, y, z)
            },
        )
        val registered = monitor.start()
        stepMonitor = monitor
        val initialStatus = monitor.status(SystemClock.elapsedRealtime())
        DetectionStateRepository.setSteps(initialStatus)
        Log.i(
            TAG,
            "Monitor de pasos: fuente=${initialStatus.source}, registro=${registered}, ${initialStatus.message}",
        )
        if (!registered) return
        stepJob = lifecycleScope.launch {
            while (isActive) {
                val nowMs = SystemClock.elapsedRealtime()
                val status = monitor.status(nowMs)
                DetectionStateRepository.setSteps(status)
                Log.i(
                    TAG,
                    "DiagPasos nowMs=$nowMs seq=${status.sequenceSteps} " +
                        "cad=${String.format(Locale.US, "%.2f", status.cadenceStepsPerSecond)} " +
                        "desdeUltimo=${status.msSinceLastStep} " +
                        "movimiento=${status.recentMovement} motivo=[${status.sustainedReason}]",
                )
                delay(500L)
            }
        }
        cascadeJob = lifecycleScope.launch { runCascade() }
    }

    private suspend fun runCascade() {
        while (true) {
            val now = SystemClock.elapsedRealtime()
            val screenOn = getSystemService(PowerManager::class.java)?.isInteractive == true
            val movement = stepMonitor?.status(now)?.recentMovement == true
            val walkingDeltaMs = if (lastWalkingSampleMs == 0L) {
                0L
            } else {
                (now - lastWalkingSampleMs).coerceAtLeast(0L)
            }
            lastWalkingSampleMs = now
            if (screenOn && movement) {
                StatsStore.addWalkingMs(this, walkingDeltaMs)
            }
            val orient = orientationStatus
            val waitingCamera = lastCameraUseMs != 0L &&
                now - lastCameraUseMs < DetectionConfig.postCameraWaitMs
            DetectionStateRepository.setCascade(
                CascadeStatus(
                    screenOn = screenOn,
                    recentMovement = movement,
                    orientationSource = orient.source,
                    tiltDegrees = orient.tiltDegrees,
                    tiltSpreadDegrees = orient.spreadDegrees,
                    orientationStable = orient.stable,
                    orientationInRange = orient.inRange,
                    orientationOk = orient.ok,
                    faceChecked = lastFaceChecked,
                    faceOk = lastFaceOk,
                    faceDetail = lastFaceDetail,
                    faceError = lastFaceError,
                    lastAlertAt = lastAlertAtText,
                )
            )

            if (screenOn && movement && orient.ok && !cameraBusy && !cameraTestRunning && !waitingCamera) {
                cameraBusy = true
                lastCameraUseMs = now
                lastFaceChecked = true
                checkFaceAndNotify(now)
                cameraBusy = false
                delay(DetectionConfig.postCameraWaitMs)
            }
            delay(500L)
        }
    }

    private suspend fun checkFaceAndNotify(now: Long) {
        lastFaceError = ""
        try {
            var looking = false
            CameraFrameCapture(this).captureFrontFrame(this) { image ->
                looking = faceChecker?.isLookingAtScreen(image) == true
            }
            lastFaceOk = looking
            lastFaceDetail = if (looking) "rostro mirando la pantalla" else "sin rostro válido"
            if (looking && now - lastAlertMs >= DetectionConfig.alertCooldownMs) {
                val shown = AppNotifications.showAlert(this)
                lastAlertMs = SystemClock.elapsedRealtime()
                if (shown) {
                    val alertEpochMs = System.currentTimeMillis()
                    StatsStore.recordAlert(this, alertEpochMs)
                    lastAlertAtText = SimpleDateFormat(
                        "HH:mm:ss",
                        Locale.getDefault(),
                    ).format(Date(alertEpochMs))
                    lastFaceDetail = "aviso enviado"
                }
            }
        } catch (error: Exception) {
            val reason = error.message ?: error::class.java.simpleName
            lastFaceOk = false
            lastFaceDetail = ""
            lastFaceError = reason
            Log.e(TAG, "Fallo en la cascada de cámara: $reason", error)
        }
    }

    private fun stopStepMonitoring() {
        stepJob?.cancel()
        stepJob = null
        cascadeJob?.cancel()
        cascadeJob = null
        stepMonitor?.stop()
        stepMonitor = null
        faceChecker?.close()
        faceChecker = null
        cameraBusy = false
        lastCameraUseMs = 0L
        lastWalkingSampleMs = 0L
        lastAlertMs = 0L
        lastFaceChecked = false
        lastFaceOk = false
        lastFaceDetail = ""
        lastFaceError = ""
        lastAlertAtText = ""
        orientation.reset()
        orientationStatus = OrientationStatus()
        DetectionStateRepository.resetSteps()
        DetectionStateRepository.resetCascade()
    }

    private fun showForegroundNotification() {
        AppNotifications.createChannels(this)
        ServiceCompat.startForeground(
            this,
            AppNotifications.FOREGROUND_ID,
            AppNotifications.buildForegroundNotification(this, DetectionStateRepository.state.value.cameraTest),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA,
        )
        DetectionStateRepository.setServiceRunning(true)
        startNotificationWatchdog()
    }

    private fun startNotificationWatchdog() {
        if (notificationJob?.isActive == true) return
        notificationJob = lifecycleScope.launch {
            while (isActive) {
                delay(5_000L)
                if (!isForegroundNotificationVisible()) {
                    showForegroundNotification()
                }
            }
        }
    }

    private fun isForegroundNotificationVisible(): Boolean {
        val manager = getSystemService(NotificationManager::class.java) ?: return true
        return manager.activeNotifications.any { it.id == AppNotifications.FOREGROUND_ID }
    }

    private fun startCameraTest() {
        if (cameraTestRunning) return
        cameraTestRunning = true
        val seconds = (DetectionConfig.cameraTestDelayMs / 1_000L).toInt()
        DetectionStateRepository.setCameraTest(CameraTestStatus.Waiting(seconds))
        lifecycleScope.launch {
            for (left in seconds - 1 downTo 0) {
                delay(1_000L)
                DetectionStateRepository.setCameraTest(CameraTestStatus.Waiting(left))
                showForegroundNotification()
            }
            runCameraCapture()
            cameraTestRunning = false
        }
    }

    private suspend fun runCameraCapture() {
        DetectionStateRepository.setCameraTest(CameraTestStatus.Capturing)
        showForegroundNotification()
        try {
            CameraFrameCapture(this).captureFrontFrame(this) { image ->
                val stateAtCapture = ProcessLifecycleOwner.get().lifecycle.currentState
                val capturedAt = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
                val valid = stateAtCapture != Lifecycle.State.STARTED &&
                    stateAtCapture != Lifecycle.State.RESUMED
                val detail = "Frame recibido (${image.width}x${image.height})"
                Log.i(TAG, "Captura $capturedAt | estado=$stateAtCapture | válida=$valid | $detail")
                DetectionStateRepository.setCameraTest(
                    CameraTestStatus.Result(capturedAt, stateAtCapture.name, valid, detail)
                )
            }
        } catch (error: Exception) {
            Log.e(TAG, "Fallo en la captura de cámara", error)
            DetectionStateRepository.setCameraTest(
                CameraTestStatus.Error(error.message ?: error::class.java.simpleName)
            )
        }
        showForegroundNotification()
    }

    override fun onDestroy() {
        notificationJob?.cancel()
        notificationJob = null
        stopStepMonitoring()
        DetectionStateRepository.setServiceRunning(false)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "DetectionService"
        const val ACTION_START = "com.example.detectorcelular.START_DETECTION"
        const val ACTION_RUN_CAMERA_TEST = "com.example.detectorcelular.RUN_CAMERA_TEST"
        const val ACTION_STOP = "com.example.detectorcelular.STOP_DETECTION"

        fun start(context: Context, action: String = ACTION_START) {
            val intent = Intent(context, DetectionService::class.java).setAction(action)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, DetectionService::class.java).setAction(ACTION_STOP)
            context.stopService(intent)
        }
    }
}

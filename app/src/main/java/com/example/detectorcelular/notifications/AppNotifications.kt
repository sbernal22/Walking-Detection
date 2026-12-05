package com.example.detectorcelular.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.detectorcelular.R
import com.example.detectorcelular.detection.CameraTestStatus

object AppNotifications {
    const val FOREGROUND_ID = 1001
    const val ALERT_ID = 1002
    private const val RUNNING_CHANNEL = "detection_running"
    private const val ALERT_CHANNEL = "detection_alert"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(RUNNING_CHANNEL, "Detección en ejecución", NotificationManager.IMPORTANCE_LOW)
        )
        manager.createNotificationChannel(
            NotificationChannel(ALERT_CHANNEL, "Aviso de uso del celular", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    fun buildForegroundNotification(context: Context, status: CameraTestStatus): Notification {
        val text = when (status) {
            CameraTestStatus.Idle -> "Servicio activo"
            is CameraTestStatus.Waiting -> "Prueba de cámara en ${status.secondsLeft} s"
            CameraTestStatus.Capturing -> "Capturando frame..."
            is CameraTestStatus.Result ->
                "Captura ${status.capturedAt}: ${if (status.valid) "válida" else "NO válida"} (${status.lifecycleState})"
            is CameraTestStatus.Error -> "Error de cámara: ${status.message}"
        }
        return NotificationCompat.Builder(context, RUNNING_CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Detector de uso del celular")
            .setContentText(text)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showAlert(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Estás mirando el celular caminando")
            .setContentText("Guarda el teléfono y presta atención a tu entorno.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(ALERT_ID, notification)
    }
}

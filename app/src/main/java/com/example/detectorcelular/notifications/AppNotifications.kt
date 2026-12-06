package com.example.detectorcelular.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.detectorcelular.R
import com.example.detectorcelular.detection.CameraTestStatus
import com.example.detectorcelular.service.DetectionService

object AppNotifications {
    const val FOREGROUND_ID = 1001
    const val ALERT_ID = 1002
    private const val RUNNING_CHANNEL = "detection_running"
    private const val ALERT_CHANNEL = "detection_alert_v3"
    private val OLD_ALERT_CHANNELS = listOf("detection_alert", "detection_alert_v2")

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        OLD_ALERT_CHANNELS.forEach(manager::deleteNotificationChannel)
        manager.createNotificationChannel(
            NotificationChannel(
                RUNNING_CHANNEL,
                "Detección en ejecución",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
                enableVibration(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_CHANNEL,
                "Aviso de uso del celular",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                setSound(alertSoundUri(context), notificationAudioAttributes())
                enableVibration(false)
            },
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
            .setOnlyAlertOnce(true)
            .setSound(null)
            .setDefaults(0)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_stop, "Detener", stopPendingIntent(context))
            .build()
    }

    private fun stopPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DetectionService::class.java)
            .setAction(DetectionService.ACTION_STOP)
        return PendingIntent.getService(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showAlert(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) return false
        val builder = NotificationCompat.Builder(context, ALERT_CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Estás mirando el celular caminando")
            .setContentText("Guarda el teléfono y presta atención a tu entorno.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSound(alertSoundUri(context))
        }
        return try {
            NotificationManagerCompat.from(context).notify(ALERT_ID, builder.build())
            true
        } catch (error: SecurityException) {
            false
        }
    }

    private fun alertSoundUri(context: Context): Uri = Uri.parse(
        "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.alert_walking}",
    )

    private fun notificationAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
}

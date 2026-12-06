package com.example.detectorcelular.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object AppPermissions {
    fun required(context: Context): List<String> = buildList {
        add(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun missingRequired(context: Context): List<String> =
        required(context).filterNot { isGranted(context, it) }

    fun allRequiredGranted(context: Context): Boolean =
        missingRequired(context).isEmpty()

    fun activityIfNeeded(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val sensorManager = context.getSystemService(SensorManager::class.java) ?: return null
        val hasStepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
        if (!hasStepDetector) return null
        return Manifest.permission.ACTIVITY_RECOGNITION.takeIf { !isGranted(context, it) }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
        context.startActivity(intent)
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

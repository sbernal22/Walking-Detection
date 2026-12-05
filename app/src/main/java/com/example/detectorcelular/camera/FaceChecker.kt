package com.example.detectorcelular.camera

import android.annotation.SuppressLint
import androidx.camera.core.ImageProxy
import com.example.detectorcelular.detection.DetectionConfig
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.math.abs

class FaceChecker {
    private val detector: FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
    )

    @SuppressLint("UnsafeOptInUsageError")
    fun isLookingAtScreen(image: ImageProxy): Boolean {
        val input = InputImage.fromMediaImage(image.image!!, image.imageInfo.rotationDegrees)
        val faces = try {
            Tasks.await(
                detector.process(input),
                DetectionConfig.faceDetectionTimeoutMs,
                TimeUnit.MILLISECONDS,
            )
        } catch (error: TimeoutException) {
            throw IllegalStateException(
                "ML Kit timeout tras ${DetectionConfig.faceDetectionTimeoutMs} ms",
                error,
            )
        } catch (error: ExecutionException) {
            val reason = error.cause?.message ?: error.message ?: "error desconocido"
            throw IllegalStateException("ML Kit falló: $reason", error)
        } catch (error: Exception) {
            val reason = error.message ?: "error desconocido"
            throw IllegalStateException("ML Kit falló: $reason", error)
        }
        return faces.any { face ->
            val yawOk = abs(face.headEulerAngleY) <= DetectionConfig.faceYawMaxDegrees
            val pitchOk = face.headEulerAngleX >= DetectionConfig.facePitchMinDegrees &&
                face.headEulerAngleX <= DetectionConfig.facePitchMaxDegrees
            val rollOk = abs(face.headEulerAngleZ) <= DetectionConfig.faceRollMaxDegrees
            val leftEye = face.leftEyeOpenProbability ?: 0f
            val rightEye = face.rightEyeOpenProbability ?: 0f
            val eyesOk = leftEye >= DetectionConfig.eyeOpenMinProbability &&
                rightEye >= DetectionConfig.eyeOpenMinProbability
            yawOk && pitchOk && rollOk && eyesOk
        }
    }

    fun close() {
        detector.close()
    }
}

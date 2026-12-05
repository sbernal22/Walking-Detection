package com.example.detectorcelular.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CameraFrameCapture(private val context: Context) {
    suspend fun captureFrontFrame(
        lifecycleOwner: LifecycleOwner,
        onFrame: (ImageProxy) -> Unit,
    ) {
        val provider = loadProvider()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analyzerExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "camera-frame-analysis").apply { isDaemon = true }
        }
        try {
            suspendCancellableCoroutine<Unit> { continuation ->
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                val finished = AtomicBoolean(false)
                val resumed = AtomicBoolean(false)

                fun cleanup() {
                    mainExecutor.execute { provider.unbindAll() }
                    analyzerExecutor.shutdown()
                }

                fun succeed() {
                    if (resumed.compareAndSet(false, true)) continuation.resume(Unit)
                }

                fun fail(error: Throwable) {
                    if (resumed.compareAndSet(false, true)) continuation.resumeWithException(error)
                }

                analysis.setAnalyzer(analyzerExecutor) { image ->
                    if (!finished.compareAndSet(false, true)) {
                        try {
                            image.close()
                        } catch (ignored: Throwable) {
                        }
                        return@setAnalyzer
                    }
                    var failure: Throwable? = null
                    try {
                        onFrame(image)
                    } catch (error: Throwable) {
                        failure = error
                    } finally {
                        try {
                            image.close()
                        } catch (error: Throwable) {
                            if (failure == null) failure = error
                        }
                        cleanup()
                    }
                    if (failure == null) succeed() else fail(failure!!)
                }

                continuation.invokeOnCancellation {
                    if (finished.compareAndSet(false, true)) cleanup()
                }

                mainExecutor.execute {
                    try {
                        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
                    } catch (error: Throwable) {
                        if (finished.compareAndSet(false, true)) {
                            cleanup()
                            fail(error)
                        }
                    }
                }
            }
        } finally {
            mainExecutor.execute { provider.unbindAll() }
        }
    }

    private suspend fun loadProvider(): ProcessCameraProvider = suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (error: Throwable) {
                    continuation.resumeWithException(error)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }
}

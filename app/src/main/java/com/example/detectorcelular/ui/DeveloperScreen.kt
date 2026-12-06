package com.example.detectorcelular.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.detectorcelular.R
import com.example.detectorcelular.detection.CameraTestStatus
import com.example.detectorcelular.detection.DetectionConfig
import com.example.detectorcelular.detection.DetectionState
import com.example.detectorcelular.detection.StepSource
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperScreen(
    state: DetectionState,
    onCameraTest: () -> Unit,
    onBack: () -> Unit,
) {
    var showDiagnostics by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Modo desarrollador") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "Volver",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Card {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Cascada", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pantalla: ${if (state.cascade.screenOn) "SÍ" else "NO"} | " +
                            "Movimiento reciente: " +
                            (if (state.cascade.recentMovement) "SÍ" else "NO"),
                    )
                    Text(
                        "Orientación: ${state.cascade.orientationSource} | " +
                            "Inclinación: " +
                            String.format(Locale.getDefault(), "%.1f", state.cascade.tiltDegrees) +
                            "° (${DetectionConfig.orientationMinDegrees.toInt()}-" +
                            "${DetectionConfig.orientationMaxDegrees.toInt()}°)",
                    )
                    Text(
                        "Estabilidad (1 s): " +
                            String.format(
                                Locale.getDefault(),
                                "%.1f",
                                state.cascade.tiltSpreadDegrees,
                            ) +
                            "° | Pasa filtro: ${if (state.cascade.orientationOk) "SÍ" else "NO"}",
                    )
                    if (state.cascade.faceError.isNotBlank()) {
                        Text("Error: ${state.cascade.faceError}")
                    } else if (state.cascade.faceChecked) {
                        Text(
                            "Rostro: ${if (state.cascade.faceOk) "SÍ" else "NO"} " +
                                "(${state.cascade.faceDetail})",
                        )
                    }
                    if (state.cascade.lastAlertAt.isNotBlank()) {
                        Text("Último aviso: ${state.cascade.lastAlertAt}")
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Prueba de cámara", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onCameraTest) {
                        Text("Probar cámara en segundo plano")
                    }
                    when (val test = state.cameraTest) {
                        CameraTestStatus.Idle -> Text("Sin prueba")
                        is CameraTestStatus.Waiting -> Text("Captura en ${test.secondsLeft} s")
                        CameraTestStatus.Capturing -> Text("Capturando frame...")
                        is CameraTestStatus.Result -> {
                            Text("Hora de captura: ${test.capturedAt}")
                            Text("Estado de la app: ${test.lifecycleState}")
                            Text(
                                if (test.valid) {
                                    "PRUEBA VÁLIDA"
                                } else {
                                    "PRUEBA NO VÁLIDA: la app estaba visible"
                                },
                            )
                            Text(test.detail)
                        }
                        is CameraTestStatus.Error -> Text("Error: ${test.message}")
                    }
                    Text(
                        "Cambia a otra app durante la cuenta regresiva; " +
                            "si nuestra app sigue visible, la prueba no será válida.",
                        style = MaterialTheme.typography.bodySmall,
                    )

                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDiagnostics = !showDiagnostics }) {
                        Text(
                            if (showDiagnostics) {
                                "Ocultar diagnóstico"
                            } else {
                                "Mostrar diagnóstico"
                            },
                        )
                    }
                    if (showDiagnostics) {
                        Text("Diagnóstico", style = MaterialTheme.typography.titleMedium)
                        Text("Pasos totales: ${state.steps.totalSteps}")
                        Text(
                            "Pasos en ventana (${DetectionConfig.stepWindowMs / 1_000} s): " +
                                state.steps.stepsInWindow,
                        )
                        Text(
                            "Cadencia: " +
                                String.format(
                                    Locale.getDefault(),
                                    "%.2f",
                                    state.steps.cadenceStepsPerSecond,
                                ) +
                                " pasos/s",
                        )
                        Text("Pasos de la secuencia: ${state.steps.sequenceSteps}")
                        Text(
                            "Último paso hace: " +
                                (state.steps.msSinceLastStep?.let { "$it ms" } ?: "n/d"),
                        )
                        Text(
                            "Hueco máx: permitido=${state.steps.maxGapAllowedMs} ms / " +
                                "observado=" +
                                (state.steps.observedMaxGapMs?.let { "$it ms" } ?: "n/d"),
                        )
                        Text("Rechazados por minInterval: ${state.steps.rejectedCandidates}")
                        state.steps.sequenceResetGapMs?.let {
                            Text("Último reinicio de secuencia: $it ms")
                        }
                        if (state.steps.lastCandidateInfo.isNotBlank()) {
                            Text("Último candidato: ${state.steps.lastCandidateInfo}")
                        }
                        Text("Motivo del NO: ${state.steps.sustainedReason.ifBlank { "-" }}")
                        Text(
                            "Fuente de pasos: ${when (state.steps.source) {
                                StepSource.STEP_DETECTOR -> "TYPE_STEP_DETECTOR"
                                StepSource.ACCELEROMETER -> "TYPE_ACCELEROMETER"
                                StepSource.NONE -> "sin iniciar"
                            }}",
                        )
                        Text(
                            "Registro: " +
                                if (state.steps.registrationOk) "correcto" else "fallido",
                        )
                        if (state.steps.message.isNotBlank()) Text(state.steps.message)
                    }
                }
            }
        }
    }
}

package com.example.detectorcelular.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.example.detectorcelular.R
import com.example.detectorcelular.detection.DetectionStateRepository
import com.example.detectorcelular.service.DetectionService
import com.example.detectorcelular.stats.DailyStats
import com.example.detectorcelular.stats.StatsStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAB_HOME = 0
private const val TAB_PROGRESS = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetectionScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by DetectionStateRepository.state.collectAsState()
    val stats by StatsStore.state.collectAsState()
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var permissionsTick by remember { mutableStateOf(0) }
    var developerMode by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_HOME) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val action = pendingAction
        pendingAction = null
        permissionsTick++
        if (action != null && AppPermissions.allRequiredGranted(context)) {
            DetectionService.start(context, action)
        }
    }

    val view = LocalView.current
    val lifecycleOwner = view.findViewTreeLifecycleOwner()
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsTick++
                StatsStore.refreshToday(context)
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    val missingRequired = remember(permissionsTick) {
        AppPermissions.missingRequired(context)
    }

    fun requestPermissionsThen(action: String) {
        val optionalActivity = if (action == DetectionService.ACTION_START) {
            listOfNotNull(AppPermissions.activityIfNeeded(context))
        } else {
            emptyList()
        }
        val toRequest = (AppPermissions.missingRequired(context) + optionalActivity).distinct()
        if (toRequest.isEmpty()) {
            DetectionService.start(context, action)
        } else {
            pendingAction = action
            permissionLauncher.launch(toRequest.toTypedArray())
        }
    }

    if (developerMode) {
        DeveloperScreen(
            state = state,
            onCameraTest = {
                requestPermissionsThen(DetectionService.ACTION_RUN_CAMERA_TEST)
            },
            onBack = { developerMode = false },
        )
        return
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Walking Detection",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_more_vert),
                                contentDescription = "Más opciones",
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Abrir modo desarrollador") },
                                onClick = {
                                    menuExpanded = false
                                    developerMode = true
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == TAB_HOME,
                    onClick = { selectedTab = TAB_HOME },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_home),
                            contentDescription = null,
                        )
                    },
                    label = { Text("Inicio") },
                )
                NavigationBarItem(
                    selected = selectedTab == TAB_PROGRESS,
                    onClick = { selectedTab = TAB_PROGRESS },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_insights),
                            contentDescription = null,
                        )
                    },
                    label = { Text("Progreso") },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                TAB_PROGRESS -> ProgressScreen()
                else -> HomeContent(
                    active = state.serviceRunning,
                    stats = stats,
                    hasMissingPermissions = missingRequired.isNotEmpty(),
                    onToggleDetection = {
                        if (state.serviceRunning) {
                            DetectionService.stop(context)
                        } else {
                            requestPermissionsThen(DetectionService.ACTION_START)
                        }
                    },
                    onOpenSettings = { AppPermissions.openAppSettings(context) },
                    onClearStats = { StatsStore.clear(context) },
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    active: Boolean,
    stats: DailyStats,
    hasMissingPermissions: Boolean,
    onToggleDetection: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearStats: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Te avisamos si miras el celular mientras caminas.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (hasMissingPermissions) {
            PermissionWarningCard(onOpenSettings = onOpenSettings)
        }

        StatusHero(active = active, onToggle = onToggleDetection)
        TodayStatsCard(stats = stats, onClear = onClearStats)
        PrivacyNote()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatusHero(active: Boolean, onToggle: () -> Unit) {
    val container = if (active) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val onContainer = if (active) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val accent = if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Card(colors = CardDefaults.cardColors(containerColor = container)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (active) R.drawable.ic_shield else R.drawable.ic_walk,
                        ),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (active) "Detección activa" else "Detección detenida",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onContainer,
                    )
                    Text(
                        if (active) {
                            "Te avisaremos si miras el celular mientras caminas."
                        } else {
                            "Actívala para recibir avisos mientras caminas."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer.copy(alpha = 0.82f),
                    )
                }
            }
            Button(
                onClick = onToggle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = if (active) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(
                    if (active) "Detener detección" else "Empezar detección",
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun PermissionWarningCard(onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_shield),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Faltan permisos",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Text(
                "Para iniciar, se necesitan cámara y notificaciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("Abrir ajustes")
            }
        }
    }
}

@Composable
private fun TodayStatsCard(
    stats: DailyStats,
    onClear: () -> Unit,
) {
    var showConfirmation by remember { mutableStateOf(false) }

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Hoy", style = MaterialTheme.typography.titleMedium)
                Text(
                    todayLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Alertas",
                    value = stats.alertCount.toString(),
                    iconRes = R.drawable.ic_bell,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Caminando",
                    value = walkingText(stats.walkingMs),
                    iconRes = R.drawable.ic_walk,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Última alerta",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    lastAlertText(stats),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                "Aproximado. Solo cuenta con la pantalla encendida.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = { showConfirmation = true },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Borrar datos")
            }
        }
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text("Borrar datos") },
            text = { Text("Se borrarán las estadísticas de hoy. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClear()
                        showConfirmation = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrivacyNote() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_shield),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "La cámara solo comprueba si miras la pantalla. Nada se guarda ni se envía.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun todayLabel(): String {
    val format = SimpleDateFormat("d MMM", Locale("es", "ES"))
    return format.format(Date())
}

private fun lastAlertText(stats: DailyStats): String {
    val epochMs = stats.lastAlertEpochMs ?: return "Sin alertas"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
}

private fun walkingText(walkingMs: Long): String {
    val totalMinutes = walkingMs / 60_000L
    return when {
        walkingMs <= 0L -> "0 min"
        totalMinutes <= 0L -> "${walkingMs / 1_000L} s"
        totalMinutes < 60L -> "$totalMinutes min"
        else -> "${totalMinutes / 60L} h ${totalMinutes % 60L} min"
    }
}

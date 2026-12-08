package com.example.detectorcelular.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.detectorcelular.R
import com.example.detectorcelular.stats.DailyStats
import com.example.detectorcelular.stats.StatsStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DayPoint(
    val label: String,
    val walkingMs: Long,
    val alerts: Int,
    val isToday: Boolean,
)

@Composable
fun ProgressScreen(modifier: Modifier = Modifier) {
    val history by StatsStore.history.collectAsState()
    val days = lastSevenDays(history)
    val weekWalkingMs = days.sumOf { it.walkingMs }
    val weekAlerts = days.sumOf { it.alerts }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WeekSummaryCard(weekWalkingMs = weekWalkingMs, weekAlerts = weekAlerts)
        WeekBarsCard(days = days)
        Text(
            "Solo se cuenta mientras la detección está activa y la pantalla encendida.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WeekSummaryCard(weekWalkingMs: Long, weekAlerts: Int) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Esta semana",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        minutesText(weekWalkingMs),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "Caminando",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 20.dp),
                ) {
                    Text(
                        weekAlerts.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        if (weekAlerts == 1) "Alerta" else "Alertas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekBarsCard(days: List<DayPoint>) {
    val maxWalkingMs = days.maxOfOrNull { it.walkingMs }?.coerceAtLeast(1L) ?: 1L
    val minBarHeight = 6.dp
    val maxBarHeight = 104.dp

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Últimos 7 días", style = MaterialTheme.typography.titleMedium)
            Text(
                "Minutos caminando por día",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            if (days.all { it.walkingMs == 0L }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_walk),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Aún no hay actividad", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Inicia la detección para empezar a registrar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    days.forEach { day ->
                        val fraction = day.walkingMs.toFloat() / maxWalkingMs.toFloat()
                        val barHeight = minBarHeight + (maxBarHeight - minBarHeight) * fraction
                        val barColor = if (day.isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Box(
                                modifier = Modifier.height(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (day.walkingMs > 0L) {
                                    Text(
                                        "${day.walkingMs / 60_000L}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(barColor),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                day.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (day.isToday) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun lastSevenDays(history: List<DailyStats>): List<DayPoint> {
    val byDate = history.associateBy { it.date }
    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labels = arrayOf("", "dom", "lun", "mar", "mié", "jue", "vie", "sáb")
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, -6)
    val days = mutableListOf<DayPoint>()
    repeat(7) { index ->
        val key = keyFormat.format(calendar.time)
        val stored = byDate[key]
        days += DayPoint(
            label = labels[calendar.get(Calendar.DAY_OF_WEEK)],
            walkingMs = stored?.walkingMs ?: 0L,
            alerts = stored?.alertCount ?: 0,
            isToday = index == 6,
        )
        calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return days
}

private fun minutesText(walkingMs: Long): String {
    val totalMinutes = walkingMs / 60_000L
    return when {
        totalMinutes <= 0L -> "0 min"
        totalMinutes < 60L -> "$totalMinutes min"
        else -> "${totalMinutes / 60L} h ${totalMinutes % 60L} min"
    }
}

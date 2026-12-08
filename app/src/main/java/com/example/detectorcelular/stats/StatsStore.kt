package com.example.detectorcelular.stats

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyStats(
    val date: String = "",
    val alertCount: Int = 0,
    val lastAlertEpochMs: Long? = null,
    val walkingMs: Long = 0L,
)

object StatsStore {
    private const val FILE = "detector_stats"
    private const val KEY_DATE = "date"
    private const val KEY_ALERT_COUNT = "alert_count"
    private const val KEY_LAST_ALERT = "last_alert_epoch_ms"
    private const val KEY_WALKING_MS = "walking_ms"
    private const val KEY_HISTORY = "history"
    private const val HISTORY_LIMIT = 14
    private const val ITEM_SEPARATOR = ";"
    private const val FIELD_SEPARATOR = ","
    private const val MAX_WALKING_DELTA_MS = 1_500L

    private val _state = MutableStateFlow(DailyStats(date = todayKey()))
    val state: StateFlow<DailyStats> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<DailyStats>>(emptyList())
    val history: StateFlow<List<DailyStats>> = _history.asStateFlow()

    @Synchronized
    fun initialize(context: Context) {
        refreshToday(context)
    }

    @Synchronized
    fun refreshToday(context: Context) {
        val today = todayKey()
        val stored = read(context)
        val current = if (stored.date == today) stored else DailyStats(date = today)
        if (current != stored) persist(context, current)
        _state.value = current
        _history.value = mergeHistory(readHistory(context), current)
    }

    @Synchronized
    fun recordAlert(context: Context, epochMs: Long = System.currentTimeMillis()) {
        val current = loadToday(context)
        val updated = current.copy(
            alertCount = current.alertCount + 1,
            lastAlertEpochMs = epochMs,
        )
        persist(context, updated)
        _state.value = updated
    }

    @Synchronized
    fun addWalkingMs(context: Context, deltaMs: Long) {
        if (deltaMs <= 0L) return
        val current = loadToday(context)
        val updated = current.copy(
            walkingMs = current.walkingMs + deltaMs.coerceAtMost(MAX_WALKING_DELTA_MS),
        )
        persist(context, updated)
        _state.value = updated
    }

    @Synchronized
    fun clear(context: Context) {
        val reset = DailyStats(date = todayKey())
        persist(context, reset)
        _state.value = reset
    }

    private fun loadToday(context: Context): DailyStats {
        val today = todayKey()
        val stored = read(context)
        return if (stored.date == today) stored else DailyStats(date = today)
    }

    private fun read(context: Context): DailyStats {
        val preferences = preferences(context)
        return DailyStats(
            date = preferences.getString(KEY_DATE, "") ?: "",
            alertCount = preferences.getInt(KEY_ALERT_COUNT, 0),
            lastAlertEpochMs = preferences.getLong(KEY_LAST_ALERT, 0L).takeIf { it > 0L },
            walkingMs = preferences.getLong(KEY_WALKING_MS, 0L),
        )
    }

    private fun persist(context: Context, stats: DailyStats) {
        val history = mergeHistory(readHistory(context), stats)
        preferences(context).edit()
            .putString(KEY_DATE, stats.date)
            .putInt(KEY_ALERT_COUNT, stats.alertCount)
            .putLong(KEY_LAST_ALERT, stats.lastAlertEpochMs ?: 0L)
            .putLong(KEY_WALKING_MS, stats.walkingMs)
            .putString(KEY_HISTORY, encodeHistory(history))
            .apply()
        _history.value = history
    }

    private fun mergeHistory(current: List<DailyStats>, stats: DailyStats): List<DailyStats> {
        if (stats.date.isBlank()) return current
        return (current.filterNot { it.date == stats.date } + stats)
            .sortedBy { it.date }
            .takeLast(HISTORY_LIMIT)
    }

    private fun readHistory(context: Context): List<DailyStats> {
        val raw = preferences(context).getString(KEY_HISTORY, "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_SEPARATOR).mapNotNull { item ->
            val parts = item.split(FIELD_SEPARATOR)
            if (parts.size != 4 || parts[0].isBlank()) return@mapNotNull null
            DailyStats(
                date = parts[0],
                alertCount = parts[1].toIntOrNull() ?: 0,
                lastAlertEpochMs = parts[2].toLongOrNull()?.takeIf { it > 0L },
                walkingMs = parts[3].toLongOrNull() ?: 0L,
            )
        }
    }

    private fun encodeHistory(history: List<DailyStats>): String =
        history.joinToString(ITEM_SEPARATOR) { stats ->
            listOf(
                stats.date,
                stats.alertCount.toString(),
                (stats.lastAlertEpochMs ?: 0L).toString(),
                stats.walkingMs.toString(),
            ).joinToString(FIELD_SEPARATOR)
        }

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

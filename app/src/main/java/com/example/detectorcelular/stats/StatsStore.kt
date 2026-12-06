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
    private const val MAX_WALKING_DELTA_MS = 1_500L

    private val _state = MutableStateFlow(DailyStats(date = todayKey()))
    val state: StateFlow<DailyStats> = _state.asStateFlow()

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
        preferences(context).edit()
            .putString(KEY_DATE, stats.date)
            .putInt(KEY_ALERT_COUNT, stats.alertCount)
            .putLong(KEY_LAST_ALERT, stats.lastAlertEpochMs ?: 0L)
            .putLong(KEY_WALKING_MS, stats.walkingMs)
            .apply()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}

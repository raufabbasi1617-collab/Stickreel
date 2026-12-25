package com.example.data.local

import android.content.Context
import com.example.data.model.DAILY_FREE_VIDEO_LIMIT
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale

data class DailyQuotaState(
    val usedToday: Int = 0,
    val limit: Int = DAILY_FREE_VIDEO_LIMIT,
    val dateKey: String = "",
    val resetCountdown: String = "00:00:00",
) {
    val remaining: Int get() = (limit - usedToday).coerceAtLeast(0)
    val canGenerate: Boolean get() = remaining > 0
}

class DailyQuotaManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readState())
    val state: StateFlow<DailyQuotaState> = _state.asStateFlow()

    fun refresh(): DailyQuotaState {
        val fresh = readState()
        _state.value = fresh
        return fresh
    }

    fun canGenerate(): Boolean = refresh().canGenerate

    fun recordSuccessfulGeneration() {
        val today = currentDateKey()
        val storedDate = prefs.getString(KEY_DATE, null)
        val currentCount = if (storedDate == today) prefs.getInt(KEY_COUNT, 0) else 0
        val updatedCount = (currentCount + 1).coerceAtMost(DAILY_FREE_VIDEO_LIMIT)
        prefs.edit()
            .putString(KEY_DATE, today)
            .putInt(KEY_COUNT, updatedCount)
            .apply()
        _state.value = DailyQuotaState(
            usedToday = updatedCount,
            limit = DAILY_FREE_VIDEO_LIMIT,
            dateKey = today,
            resetCountdown = computeCountdownToMidnight(),
        )
    }

    private fun readState(): DailyQuotaState {
        val today = currentDateKey()
        val storedDate = prefs.getString(KEY_DATE, null)
        val used = if (storedDate == today) {
            prefs.getInt(KEY_COUNT, 0).coerceIn(0, DAILY_FREE_VIDEO_LIMIT)
        } else {
            prefs.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_COUNT, 0)
                .apply()
            0
        }
        return DailyQuotaState(
            usedToday = used,
            limit = DAILY_FREE_VIDEO_LIMIT,
            dateKey = today,
            resetCountdown = computeCountdownToMidnight(),
        )
    }

    private fun currentDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    private fun computeCountdownToMidnight(): String {
        val now = Calendar.getInstance()
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffSeconds = ((midnight.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
        val hours = diffSeconds / 3600L
        val minutes = (diffSeconds % 3600L) / 60L
        val seconds = diffSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    companion object {
        private const val PREFS_NAME = "stickreel_daily_quota"
        private const val KEY_DATE = "quota_date"
        private const val KEY_COUNT = "quota_used_count"
    }
}

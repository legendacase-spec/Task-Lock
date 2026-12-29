package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.BonusDurationOption
import com.example.data.model.LockMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.taskLockDataStore: DataStore<Preferences> by preferencesDataStore(name = "tasklock_prefs")

data class TaskLockPrefsState(
    val lockMode: LockMode = LockMode.ALL_APPS,
    val weekdayRequiredTasks: Int = 5,
    val weekendRequiredTasks: Int = 5,
    val hardModeEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val activeDateKey: String = "",
    val isPhoneUnlocked: Boolean = false,
    val hardModeRound: Int = 0,
    val hardModeBaselineCompleted: Int = 0,
    val screenTimeUsedSeconds: Int = 0,
    val lastTimerTickMillis: Long = 0L,
    val monthlyRewardClaimedMonth: String = "",
    val monthlyRewardClaimedDay: String = "",
    val monthlyRewardExpiresAtMillis: Long = 0L,
    val monthlyRewardDuration: BonusDurationOption = BonusDurationOption.FULL_DAY,
    val extraBonusSecondsToday: Int = 0,
    val extraTaskBonusCountToday: Int = 0,
    val claimedMilestoneDays: Set<Int> = emptySet(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastCompletedDateKey: String = "",
    val todayAssignedTaskIds: List<Long> = emptyList(),
    val coachBannerDismissed: Boolean = false,
)

class TaskLockPreferences(private val context: Context) {

    object Keys {
        val LOCK_MODE = stringPreferencesKey("lock_mode")
        val WEEKDAY_REQUIRED = intPreferencesKey("weekday_required_tasks")
        val WEEKEND_REQUIRED = intPreferencesKey("weekend_required_tasks")
        val HARD_MODE = booleanPreferencesKey("hard_mode_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ACTIVE_DATE_KEY = stringPreferencesKey("active_date_key")
        val IS_UNLOCKED = booleanPreferencesKey("is_phone_unlocked")
        val HARD_MODE_ROUND = intPreferencesKey("hard_mode_round")
        val HARD_MODE_BASELINE = intPreferencesKey("hard_mode_baseline_completed")
        val SCREEN_TIME_USED_SEC = intPreferencesKey("screen_time_used_sec")
        val LAST_TIMER_TICK_MILLIS = longPreferencesKey("last_timer_tick_millis")
        val MONTHLY_REWARD_MONTH = stringPreferencesKey("monthly_reward_month")
        val MONTHLY_REWARD_DAY = stringPreferencesKey("monthly_reward_day")
        val MONTHLY_REWARD_EXPIRES = longPreferencesKey("monthly_reward_expires_millis")
        val MONTHLY_REWARD_DURATION = stringPreferencesKey("monthly_reward_duration")
        val EXTRA_BONUS_SEC_TODAY = intPreferencesKey("extra_bonus_sec_today")
        val EXTRA_TASK_BONUS_COUNT = intPreferencesKey("extra_task_bonus_count_today")
        val CLAIMED_MILESTONES = stringSetPreferencesKey("claimed_milestone_days")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val LONGEST_STREAK = intPreferencesKey("longest_streak")
        val LAST_COMPLETED_DATE = stringPreferencesKey("last_completed_date_key")
        val TODAY_TASK_IDS = stringPreferencesKey("today_assigned_task_ids")
        val COACH_BANNER_DISMISSED = booleanPreferencesKey("coach_banner_dismissed")
    }

    val stateFlow: Flow<TaskLockPrefsState> = context.taskLockDataStore.data.map { prefs ->
        val assignedRaw = prefs[Keys.TODAY_TASK_IDS].orEmpty()
        val assignedIds = if (assignedRaw.isBlank()) {
            emptyList()
        } else {
            assignedRaw.split(",").mapNotNull { it.trim().toLongOrNull() }
        }
        val milestones = prefs[Keys.CLAIMED_MILESTONES].orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        TaskLockPrefsState(
            lockMode = LockMode.fromName(prefs[Keys.LOCK_MODE].orEmpty()),
            weekdayRequiredTasks = (prefs[Keys.WEEKDAY_REQUIRED] ?: 5).coerceIn(1, 12),
            weekendRequiredTasks = (prefs[Keys.WEEKEND_REQUIRED] ?: 5).coerceIn(1, 12),
            hardModeEnabled = prefs[Keys.HARD_MODE] ?: false,
            themeMode = AppThemeMode.fromName(prefs[Keys.THEME_MODE].orEmpty()),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            activeDateKey = prefs[Keys.ACTIVE_DATE_KEY].orEmpty(),
            isPhoneUnlocked = prefs[Keys.IS_UNLOCKED] ?: false,
            hardModeRound = prefs[Keys.HARD_MODE_ROUND] ?: 0,
            hardModeBaselineCompleted = prefs[Keys.HARD_MODE_BASELINE] ?: 0,
            screenTimeUsedSeconds = (prefs[Keys.SCREEN_TIME_USED_SEC] ?: 0).coerceAtLeast(0),
            lastTimerTickMillis = prefs[Keys.LAST_TIMER_TICK_MILLIS] ?: 0L,
            monthlyRewardClaimedMonth = prefs[Keys.MONTHLY_REWARD_MONTH].orEmpty(),
            monthlyRewardClaimedDay = prefs[Keys.MONTHLY_REWARD_DAY].orEmpty(),
            monthlyRewardExpiresAtMillis = prefs[Keys.MONTHLY_REWARD_EXPIRES] ?: 0L,
            monthlyRewardDuration = BonusDurationOption.fromName(prefs[Keys.MONTHLY_REWARD_DURATION].orEmpty()),
            extraBonusSecondsToday = (prefs[Keys.EXTRA_BONUS_SEC_TODAY] ?: 0).coerceAtLeast(0),
            extraTaskBonusCountToday = prefs[Keys.EXTRA_TASK_BONUS_COUNT] ?: 0,
            claimedMilestoneDays = milestones,
            currentStreak = (prefs[Keys.CURRENT_STREAK] ?: 0).coerceAtLeast(0),
            longestStreak = (prefs[Keys.LONGEST_STREAK] ?: 0).coerceAtLeast(0),
            lastCompletedDateKey = prefs[Keys.LAST_COMPLETED_DATE].orEmpty(),
            todayAssignedTaskIds = assignedIds,
            coachBannerDismissed = prefs[Keys.COACH_BANNER_DISMISSED] ?: false,
        )
    }

    suspend fun update(block: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.taskLockDataStore.edit { block(it) }
    }
}

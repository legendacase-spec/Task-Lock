package com.example.data.repository

import android.content.Context
import com.example.data.db.DailyRecordEntity
import com.example.data.db.DefaultTasks
import com.example.data.db.LockedAppEntity
import com.example.data.db.TaskCompletionEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskLockDao
import com.example.data.model.AppThemeMode
import com.example.data.model.BonusDurationOption
import com.example.data.model.LockMode
import com.example.data.model.STREAK_MILESTONES
import com.example.data.model.TaskCategory
import com.example.data.preferences.TaskLockPreferences
import com.example.data.preferences.TaskLockPrefsState
import com.example.service.LockEnforcementState
import com.example.util.DateUtils
import com.example.util.PhotoProofStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.random.Random

class TaskLockRepository(
    private val context: Context,
    private val dao: TaskLockDao,
    private val prefs: TaskLockPreferences,
) {
    val allTasksFlow: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val prefsFlow: Flow<TaskLockPrefsState> = prefs.stateFlow
    val lockedAppsFlow: Flow<List<LockedAppEntity>> = dao.observeLockedApps()
    val recentDailyRecordsFlow: Flow<List<DailyRecordEntity>> = dao.observeRecentDailyRecords(14)

    fun observeCompletionsForDate(dateKey: String): Flow<List<TaskCompletionEntity>> =
        dao.observeCompletionsForDate(dateKey)

    suspend fun initializeIfNeeded() {
        // Ensure all 35 built-in tasks are present
        dao.insertTasksIgnore(DefaultTasks.all)
        ensureCurrentDayRolledOver()
        syncEnforcementBridge()
    }

    suspend fun ensureCurrentDayRolledOver(nowMillis: Long = System.currentTimeMillis()): TaskLockPrefsState {
        val current = prefs.stateFlow.first()
        val today = DateUtils.todayKey(nowMillis)
        val yesterday = DateUtils.yesterdayKey(nowMillis)

        if (current.activeDateKey == today && current.todayAssignedTaskIds.isNotEmpty()) {
            // Catch up any expired monthly temporary bonus mid-day
            if (current.monthlyRewardExpiresAtMillis > 0L && nowMillis >= current.monthlyRewardExpiresAtMillis) {
                prefs.update {
                    it[TaskLockPreferences.Keys.MONTHLY_REWARD_EXPIRES] = 0L
                }
            }
            // Catch up elapsed unlock time if app was backgrounded while unlocked
            if (current.isPhoneUnlocked && current.lastTimerTickMillis > 0L) {
                val deltaSec = ((nowMillis - current.lastTimerTickMillis) / 1000L).toInt().coerceIn(0, 6 * 3600)
                if (deltaSec >= 2) {
                    val refreshed = prefs.stateFlow.first()
                    val limitSec = computeEffectiveDailyLimitSeconds(refreshed, nowMillis)
                    val newUsed = (refreshed.screenTimeUsedSeconds + deltaSec).coerceAtMost(limitSec)
                    val expired = newUsed >= limitSec
                    prefs.update {
                        it[TaskLockPreferences.Keys.SCREEN_TIME_USED_SEC] = newUsed
                        it[TaskLockPreferences.Keys.LAST_TIMER_TICK_MILLIS] = if (expired) 0L else nowMillis
                        if (expired) {
                            it[TaskLockPreferences.Keys.IS_UNLOCKED] = false
                        }
                    }
                    persistTodayRecord(nowMillis)
                }
            }
            return prefs.stateFlow.first()
        }

        // Day changed or first launch — finalize previous day's streak validity
        val streakBroken = current.lastCompletedDateKey.isNotEmpty() &&
            current.lastCompletedDateKey != today &&
            current.lastCompletedDateKey != yesterday

        val newStreak = if (streakBroken) 0 else current.currentStreak

        val allTasks = dao.getAllTasksOnce()
        val required = if (DateUtils.isWeekend(nowMillis)) {
            current.weekendRequiredTasks
        } else {
            current.weekdayRequiredTasks
        }
        val curatedIds = selectDailyTaskIds(allTasks, today, required.coerceAtLeast(5))

        prefs.update {
            it[TaskLockPreferences.Keys.ACTIVE_DATE_KEY] = today
            it[TaskLockPreferences.Keys.IS_UNLOCKED] = false
            it[TaskLockPreferences.Keys.HARD_MODE_ROUND] = 0
            it[TaskLockPreferences.Keys.HARD_MODE_BASELINE] = 0
            it[TaskLockPreferences.Keys.SCREEN_TIME_USED_SEC] = 0
            it[TaskLockPreferences.Keys.LAST_TIMER_TICK_MILLIS] = 0L
            it[TaskLockPreferences.Keys.EXTRA_BONUS_SEC_TODAY] = 0
            it[TaskLockPreferences.Keys.EXTRA_TASK_BONUS_COUNT] = 0
            // Clear any temporary monthly reward from a previous day!
            if (current.monthlyRewardClaimedDay != today) {
                it[TaskLockPreferences.Keys.MONTHLY_REWARD_EXPIRES] = 0L
            }
            it[TaskLockPreferences.Keys.CURRENT_STREAK] = newStreak
            it[TaskLockPreferences.Keys.TODAY_TASK_IDS] = curatedIds.joinToString(",")
        }

        persistTodayRecord(nowMillis)
        syncEnforcementBridge()
        return prefs.stateFlow.first()
    }

    private fun selectDailyTaskIds(allTasks: List<TaskEntity>, dateKey: String, count: Int): List<Long> {
        if (allTasks.isEmpty()) return emptyList()
        val rng = Random(DateUtils.daySeed(dateKey))
        // Keep balanced variety across categories
        val byCategory = allTasks.groupBy { it.category }.values.map { it.shuffled(rng) }.shuffled(rng)
        val picked = mutableListOf<Long>()
        var round = 0
        while (picked.size < count && picked.size < allTasks.size) {
            var addedAny = false
            for (group in byCategory) {
                if (round < group.size && picked.size < count) {
                    picked.add(group[round].id)
                    addedAny = true
                }
            }
            if (!addedAny) break
            round++
        }
        return picked
    }

    fun isMonthlyBonusActive(state: TaskLockPrefsState, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val today = DateUtils.todayKey(nowMillis)
        return state.monthlyRewardClaimedDay == today &&
            state.monthlyRewardExpiresAtMillis > nowMillis
    }

    fun computeEffectiveDailyLimitSeconds(
        state: TaskLockPrefsState,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        val monthlyBonus = if (isMonthlyBonusActive(state, nowMillis)) MONTHLY_BONUS_SECONDS else 0
        return BASE_DAILY_LIMIT_SECONDS + monthlyBonus + state.extraBonusSecondsToday
    }

    fun getRequiredTaskCount(state: TaskLockPrefsState, nowMillis: Long = System.currentTimeMillis()): Int {
        return if (DateUtils.isWeekend(nowMillis)) state.weekendRequiredTasks else state.weekdayRequiredTasks
    }

    suspend fun toggleTaskCompletion(
        taskId: Long,
        note: String? = null,
        photoPath: String? = null,
    ): String? {
        val now = System.currentTimeMillis()
        val state = ensureCurrentDayRolledOver(now)
        val today = DateUtils.todayKey(now)
        val existingList = dao.getCompletionsForDateOnce(today)
        val existing = existingList.firstOrNull { it.taskId == taskId }

        if (existing != null && note == null && photoPath == null) {
            dao.deleteCompletion(today, taskId)
        } else {
            dao.upsertCompletion(
                TaskCompletionEntity(
                    dateKey = today,
                    taskId = taskId,
                    completedAtMillis = now,
                    photoPath = photoPath ?: existing?.photoPath,
                    note = note ?: existing?.note,
                ),
            )
        }

        val updatedCount = dao.getCompletionsForDateOnce(today).size
        val required = getRequiredTaskCount(state, now)
        val message = evaluateStreakAndBonuses(state, today, updatedCount, required)
        persistTodayRecord(now)
        return message
    }

    suspend fun attachProofToTask(taskId: Long, photoPath: String?, note: String?) {
        val now = System.currentTimeMillis()
        val state = ensureCurrentDayRolledOver(now)
        val today = DateUtils.todayKey(now)
        val existing = dao.getCompletionsForDateOnce(today).firstOrNull { it.taskId == taskId }
        if (photoPath != null && existing?.photoPath != null && existing.photoPath != photoPath) {
            PhotoProofStorage.deleteProofFile(existing.photoPath)
        }
        dao.upsertCompletion(
            TaskCompletionEntity(
                dateKey = today,
                taskId = taskId,
                completedAtMillis = existing?.completedAtMillis ?: now,
                photoPath = photoPath ?: existing?.photoPath,
                note = note ?: existing?.note,
            ),
        )
        val updatedCount = dao.getCompletionsForDateOnce(today).size
        evaluateStreakAndBonuses(state, today, updatedCount, getRequiredTaskCount(state, now))
        persistTodayRecord(now)
    }

    suspend fun removePhotoProof(taskId: Long) {
        val today = DateUtils.todayKey()
        val existing = dao.getCompletionsForDateOnce(today).firstOrNull { it.taskId == taskId } ?: return
        PhotoProofStorage.deleteProofFile(existing.photoPath)
        dao.upsertCompletion(existing.copy(photoPath = null))
    }

    private suspend fun evaluateStreakAndBonuses(
        state: TaskLockPrefsState,
        today: String,
        completedCount: Int,
        required: Int,
    ): String? {
        var toastMessage: String? = null
        var streak = state.currentStreak
        var longest = state.longestStreak
        var lastCompleted = state.lastCompletedDateKey
        var extraBonusSec = state.extraBonusSecondsToday
        var extraCountAwarded = state.extraTaskBonusCountToday
        val claimedMilestones = state.claimedMilestoneDays.toMutableSet()

        // 1. Streak credit when hitting daily goal for the first time today
        if (completedCount >= required && lastCompleted != today) {
            val yesterday = DateUtils.yesterdayKey()
            streak = if (lastCompleted == yesterday) streak + 1 else 1
            if (streak > longest) longest = streak
            lastCompleted = today
            toastMessage = "Daily goal complete! Streak is now $streak day${if (streak == 1) "" else "s"}."

            // Check streak milestones
            val newMilestone = STREAK_MILESTONES.lastOrNull { streak >= it.days && it.days !in claimedMilestones }
            if (newMilestone != null) {
                claimedMilestones.add(newMilestone.days)
                extraBonusSec += newMilestone.bonusMinutes * 60
                toastMessage = "${newMilestone.title}! +${newMilestone.bonusMinutes} temporary bonus min today."
            }
        }

        // 2. Extra task temporary bonus: +5 min per 2 tasks beyond required (max 3 tiers = +15 min)
        val extraCompleted = (completedCount - required).coerceAtLeast(0)
        val eligibleTiers = (extraCompleted / 2).coerceAtMost(3)
        if (eligibleTiers > extraCountAwarded) {
            val newlyEarned = eligibleTiers - extraCountAwarded
            extraCountAwarded = eligibleTiers
            extraBonusSec += newlyEarned * 5 * 60
            toastMessage = "Bonus habit! +${newlyEarned * 5} temporary min added for today."
        }

        prefs.update {
            it[TaskLockPreferences.Keys.CURRENT_STREAK] = streak
            it[TaskLockPreferences.Keys.LONGEST_STREAK] = longest
            it[TaskLockPreferences.Keys.LAST_COMPLETED_DATE] = lastCompleted
            it[TaskLockPreferences.Keys.EXTRA_BONUS_SEC_TODAY] = extraBonusSec
            it[TaskLockPreferences.Keys.EXTRA_TASK_BONUS_COUNT] = extraCountAwarded
            it[TaskLockPreferences.Keys.CLAIMED_MILESTONES] = claimedMilestones.map { d -> d.toString() }.toSet()
        }
        return toastMessage
    }

    suspend fun unlockPhone(): Boolean {
        val now = System.currentTimeMillis()
        val state = ensureCurrentDayRolledOver(now)
        val today = DateUtils.todayKey(now)
        val completedCount = dao.getCompletionsForDateOnce(today).size
        val required = getRequiredTaskCount(state, now)

        val effectiveCompleted = if (state.hardModeEnabled && state.hardModeRound > 0) {
            completedCount - state.hardModeBaselineCompleted
        } else {
            completedCount
        }
        if (effectiveCompleted < required) return false

        val limitSec = computeEffectiveDailyLimitSeconds(state, now)
        val isHardModeReset = state.hardModeEnabled && state.screenTimeUsedSeconds >= limitSec

        prefs.update {
            it[TaskLockPreferences.Keys.IS_UNLOCKED] = true
            it[TaskLockPreferences.Keys.LAST_TIMER_TICK_MILLIS] = now
            if (isHardModeReset) {
                // Hard mode grants a fresh session after completing another round of tasks
                it[TaskLockPreferences.Keys.SCREEN_TIME_USED_SEC] = 0
            }
        }
        persistTodayRecord(now)
        syncEnforcementBridge()
        return true
    }

    suspend fun lockPhoneNow() {
        val now = System.currentTimeMillis()
        val state = prefs.stateFlow.first()
        val today = DateUtils.todayKey(now)
        val completedCount = dao.getCompletionsForDateOnce(today).size
        prefs.update {
            it[TaskLockPreferences.Keys.IS_UNLOCKED] = false
            it[TaskLockPreferences.Keys.LAST_TIMER_TICK_MILLIS] = 0L
            if (state.hardModeEnabled && state.screenTimeUsedSeconds >= computeEffectiveDailyLimitSeconds(state, now)) {
                it[TaskLockPreferences.Keys.HARD_MODE_ROUND] = state.hardModeRound + 1
                it[TaskLockPreferences.Keys.HARD_MODE_BASELINE] = completedCount
            }
        }
        persistTodayRecord(now)
        syncEnforcementBridge()
    }

    suspend fun tickOneSecond(): TickResult {
        val now = System.currentTimeMillis()
        val state = prefs.stateFlow.first()
        if (!state.isPhoneUnlocked) return TickResult.StillLocked

        val limitSec = computeEffectiveDailyLimitSeconds(state, now)
        val newUsed = state.screenTimeUsedSeconds + 1
        val remaining = (limitSec - newUsed).coerceAtLeast(0)

        if (remaining <= 0) {
            val today = DateUtils.todayKey(now)
            val completedCount = dao.getCompletionsForDateOnce(today).size
            prefs.update {
                it[TaskLockPreferences.Keys.SCREEN_TIME_USED_SEC] = limitSec
                it[TaskLockPreferences.Keys.IS_UNLOCKED] = false
                it[TaskLockPreferences.Keys.LAST_TIMER_TICK_MILLIS] = 0L
                if (state.hardModeEnabled) {
                    it[TaskLockPreferences.Keys.HARD_MODE_ROUND] = state.hardModeRound + 1
                    it[TaskLockPreferences.Keys.HARD_MODE_BASELINE] = completedCount
                }
            }
            persistTodayRecord(now)
            syncEnforcementBridge()
            return TickResult.ExpiredAndLocked
        }

        prefs.update {
            it[TaskLockPreferences.Keys.SCREEN_TIME_USED_SEC] = newUsed
            it[TaskLockPreferences.Keys.LAST_TIMER_TICK_MILLIS] = now
        }
        if (newUsed % 15 == 0) {
            persistTodayRecord(now)
        }
        return if (remaining == 5 * 60) TickResult.FiveMinutesWarning else TickResult.Ticking(remaining)
    }

    suspend fun claimMonthlyBonus(durationOption: BonusDurationOption): Boolean {
        val now = System.currentTimeMillis()
        val state = ensureCurrentDayRolledOver(now)
        val currentMonth = DateUtils.currentMonthKey(now)
        if (state.monthlyRewardClaimedMonth == currentMonth) return false

        val today = DateUtils.todayKey(now)
        val endOfToday = DateUtils.endOfTodayMillis(now)
        val expiresAt = when (durationOption) {
            BonusDurationOption.FULL_DAY -> endOfToday
            else -> (now + durationOption.durationMillis).coerceAtMost(endOfToday)
        }

        prefs.update {
            it[TaskLockPreferences.Keys.MONTHLY_REWARD_MONTH] = currentMonth
            it[TaskLockPreferences.Keys.MONTHLY_REWARD_DAY] = today
            it[TaskLockPreferences.Keys.MONTHLY_REWARD_EXPIRES] = expiresAt
            it[TaskLockPreferences.Keys.MONTHLY_REWARD_DURATION] = durationOption.name
        }
        persistTodayRecord(now)
        return true
    }

    suspend fun addCustomTask(
        title: String,
        category: TaskCategory,
        durationHint: String,
        supportsPhotoProof: Boolean,
        requiresNote: Boolean,
        pinToToday: Boolean = true,
    ): Long {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return -1L
        val id = dao.insertTask(
            TaskEntity(
                title = cleanTitle,
                category = category.name,
                durationHint = durationHint.trim().ifEmpty { "2 min" },
                isCustom = true,
                supportsPhotoProof = supportsPhotoProof,
                requiresNote = requiresNote,
                sortOrder = 999,
            ),
        )
        if (pinToToday && id > 0L) {
            pinTaskToToday(id)
        }
        return id
    }

    suspend fun deleteCustomTask(taskId: Long) {
        dao.deleteCustomTask(taskId)
        val state = prefs.stateFlow.first()
        if (taskId in state.todayAssignedTaskIds) {
            val updated = state.todayAssignedTaskIds.filterNot { it == taskId }
            prefs.update { it[TaskLockPreferences.Keys.TODAY_TASK_IDS] = updated.joinToString(",") }
        }
    }

    suspend fun pinTaskToToday(taskId: Long) {
        val state = prefs.stateFlow.first()
        if (taskId in state.todayAssignedTaskIds) return
        val updated = listOf(taskId) + state.todayAssignedTaskIds
        prefs.update { it[TaskLockPreferences.Keys.TODAY_TASK_IDS] = updated.joinToString(",") }
    }

    suspend fun unpinTaskFromToday(taskId: Long) {
        val state = prefs.stateFlow.first()
        val updated = state.todayAssignedTaskIds.filterNot { it == taskId }
        prefs.update { it[TaskLockPreferences.Keys.TODAY_TASK_IDS] = updated.joinToString(",") }
    }

    suspend fun setLockMode(mode: LockMode) {
        prefs.update { it[TaskLockPreferences.Keys.LOCK_MODE] = mode.name }
        syncEnforcementBridge()
    }

    suspend fun toggleLockedApp(packageName: String, label: String, selected: Boolean) {
        if (selected) {
            dao.upsertLockedApp(LockedAppEntity(packageName, label))
        } else {
            dao.deleteLockedApp(packageName)
        }
        syncEnforcementBridge()
    }

    suspend fun setWeekdayRequiredTasks(count: Int) {
        prefs.update { it[TaskLockPreferences.Keys.WEEKDAY_REQUIRED] = count.coerceIn(1, 12) }
        persistTodayRecord()
    }

    suspend fun setWeekendRequiredTasks(count: Int) {
        prefs.update { it[TaskLockPreferences.Keys.WEEKEND_REQUIRED] = count.coerceIn(1, 12) }
        persistTodayRecord()
    }

    suspend fun setHardModeEnabled(enabled: Boolean) {
        prefs.update {
            it[TaskLockPreferences.Keys.HARD_MODE] = enabled
            if (!enabled) {
                it[TaskLockPreferences.Keys.HARD_MODE_ROUND] = 0
                it[TaskLockPreferences.Keys.HARD_MODE_BASELINE] = 0
            }
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        prefs.update { it[TaskLockPreferences.Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        prefs.update { it[TaskLockPreferences.Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun dismissCoachBanner() {
        prefs.update { it[TaskLockPreferences.Keys.COACH_BANNER_DISMISSED] = true }
    }

    suspend fun syncEnforcementBridge() {
        val state = prefs.stateFlow.first()
        val lockedApps = dao.getLockedAppsOnce().map { it.packageName }.toSet()
        LockEnforcementState.isLocked = !state.isPhoneUnlocked
        LockEnforcementState.lockMode = state.lockMode
        LockEnforcementState.blockedPackages = lockedApps
    }

    private suspend fun persistTodayRecord(nowMillis: Long = System.currentTimeMillis()) {
        val state = prefs.stateFlow.first()
        val today = DateUtils.todayKey(nowMillis)
        val required = getRequiredTaskCount(state, nowMillis)
        val completed = dao.getCompletionsForDateOnce(today).size
        val bonusSec = (if (isMonthlyBonusActive(state, nowMillis)) MONTHLY_BONUS_SECONDS else 0) +
            state.extraBonusSecondsToday

        dao.upsertDailyRecord(
            DailyRecordEntity(
                dateKey = today,
                requiredTasksCount = required,
                completedTasksCount = completed,
                screenTimeUsedSeconds = state.screenTimeUsedSeconds,
                baseLimitSeconds = BASE_DAILY_LIMIT_SECONDS,
                bonusSeconds = bonusSec,
                wasUnlocked = state.isPhoneUnlocked || state.screenTimeUsedSeconds > 0,
                streakQualified = completed >= required,
            ),
        )
    }

    sealed interface TickResult {
        data object StillLocked : TickResult
        data object ExpiredAndLocked : TickResult
        data object FiveMinutesWarning : TickResult
        data class Ticking(val remainingSeconds: Int) : TickResult
    }

    companion object {
        const val BASE_DAILY_LIMIT_SECONDS = 45 * 60 // 45 minutes
        const val MONTHLY_BONUS_SECONDS = 30 * 60    // +30 temporary minutes
    }
}

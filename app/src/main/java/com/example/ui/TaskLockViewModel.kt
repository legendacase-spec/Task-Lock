package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DailyRecordEntity
import com.example.data.db.TaskCompletionEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskLockDatabase
import com.example.data.model.AppThemeMode
import com.example.data.model.BonusDurationOption
import com.example.data.model.InstalledAppInfo
import com.example.data.model.LockMode
import com.example.data.model.TaskCategory
import com.example.data.preferences.TaskLockPreferences
import com.example.data.preferences.TaskLockPrefsState
import com.example.data.repository.TaskLockRepository
import com.example.util.AppUsageHelper
import com.example.util.DateUtils
import com.example.util.NotificationHelper
import com.example.util.PhotoProofStorage
import com.example.widget.TaskLockWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayTaskItem(
    val task: TaskEntity,
    val completion: TaskCompletionEntity?,
    val isPinnedToday: Boolean,
) {
    val isCompleted: Boolean get() = completion != null
}

data class DailySummaryPoint(
    val dateKey: String,
    val shortLabel: String,
    val dayNumber: String,
    val completedTasks: Int,
    val requiredTasks: Int,
    val screenTimeMinutes: Int,
    val limitMinutes: Int,
    val streakQualified: Boolean,
    val isToday: Boolean,
)

data class TaskLockUiState(
    val isLoading: Boolean = true,
    val todayKey: String = DateUtils.todayKey(),
    val headerDateLabel: String = DateUtils.headerDateLabel(),
    val isWeekend: Boolean = DateUtils.isWeekend(),
    val isPhoneUnlocked: Boolean = false,
    val lockMode: LockMode = LockMode.ALL_APPS,
    val hardModeEnabled: Boolean = false,
    val hardModeRound: Int = 0,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val requiredTasksToday: Int = 5,
    val completedTasksToday: Int = 0,
    val completedSinceRelock: Int = 0,
    val weekdayRequiredTasks: Int = 5,
    val weekendRequiredTasks: Int = 5,
    val baseLimitSeconds: Int = TaskLockRepository.BASE_DAILY_LIMIT_SECONDS,
    val monthlyBonusActive: Boolean = false,
    val monthlyBonusClaimedThisMonth: Boolean = false,
    val monthlyBonusExpiresAtMillis: Long = 0L,
    val extraBonusSecondsToday: Int = 0,
    val totalLimitSeconds: Int = TaskLockRepository.BASE_DAILY_LIMIT_SECONDS,
    val screenTimeUsedSeconds: Int = 0,
    val remainingSeconds: Int = TaskLockRepository.BASE_DAILY_LIMIT_SECONDS,
    val claimedMilestoneDays: Set<Int> = emptySet(),
    val allTasks: List<TodayTaskItem> = emptyList(),
    val todayChecklist: List<TodayTaskItem> = emptyList(),
    val weeklySummary: List<DailySummaryPoint> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val selectedLockedPackages: Set<String> = emptySet(),
    val isUsageAccessGranted: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val coachBannerDismissed: Boolean = false,
) {
    val canUnlockPhone: Boolean
        get() = !isPhoneUnlocked && completedSinceRelock >= requiredTasksToday

    val tasksRemainingToUnlock: Int
        get() = (requiredTasksToday - completedSinceRelock).coerceAtLeast(0)

    val taskProgressFraction: Float
        get() = if (requiredTasksToday <= 0) 1f
        else (completedSinceRelock.toFloat() / requiredTasksToday.toFloat()).coerceIn(0f, 1f)

    val timeRemainingFraction: Float
        get() = if (totalLimitSeconds <= 0) 0f
        else (remainingSeconds.toFloat() / totalLimitSeconds.toFloat()).coerceIn(0f, 1f)

    val isTimeExpired: Boolean
        get() = remainingSeconds <= 0
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TaskLockViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = TaskLockDatabase.getInstance(appContext)
    private val preferences = TaskLockPreferences(appContext)
    private val repository = TaskLockRepository(appContext, database.taskLockDao(), preferences)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _permissionsTick = MutableStateFlow(0)

    private val _pendingCameraTarget = MutableStateFlow<Pair<Long, String>?>(null)
    val pendingCameraTarget: StateFlow<Pair<Long, String>?> = _pendingCameraTarget.asStateFlow()

    private val todayCompletionsFlow = preferences.stateFlow
        .map { it.activeDateKey.ifBlank { DateUtils.todayKey() } }
        .flatMapLatest { dateKey -> repository.observeCompletionsForDate(dateKey) }

    val uiState: StateFlow<TaskLockUiState> = combine(
        repository.prefsFlow,
        repository.allTasksFlow,
        todayCompletionsFlow,
        repository.recentDailyRecordsFlow,
        repository.lockedAppsFlow,
    ) { prefsState, tasks, completions, records, lockedApps ->
        buildUiState(prefsState, tasks, completions, records, lockedApps.map { it.packageName }.toSet())
    }.combine(_permissionsTick) { state, _ ->
        state.copy(
            isUsageAccessGranted = AppUsageHelper.isUsageAccessGranted(appContext),
            isAccessibilityEnabled = AppUsageHelper.isAccessibilityServiceEnabled(appContext),
        )
    }.combine(_installedApps) { state, apps ->
        state.copy(
            installedApps = apps.map { it.copy(isSelected = it.packageName in state.selectedLockedPackages) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskLockUiState(),
    )

    init {
        NotificationHelper.ensureChannels(appContext)
        viewModelScope.launch {
            repository.initializeIfNeeded()
            refreshInstalledApps()
        }
        startCountdownLoop()
        startWidgetSyncLoop()
    }

    private fun buildUiState(
        prefs: TaskLockPrefsState,
        tasks: List<TaskEntity>,
        completions: List<TaskCompletionEntity>,
        records: List<DailyRecordEntity>,
        selectedPackages: Set<String>,
    ): TaskLockUiState {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayKey(now)
        val completionMap = completions.associateBy { it.taskId }
        val assignedSet = prefs.todayAssignedTaskIds.toSet()

        val allItems = tasks.map { task ->
            TodayTaskItem(
                task = task,
                completion = completionMap[task.id],
                isPinnedToday = task.id in assignedSet,
            )
        }

        // Preserve assigned order, then add any completed bonus tasks so user sees their progress
        val assignedItems = prefs.todayAssignedTaskIds.mapNotNull { id -> allItems.firstOrNull { it.task.id == id } }
        val bonusCompletedItems = allItems.filter { it.isCompleted && it.task.id !in assignedSet }
        val todayChecklist = (assignedItems + bonusCompletedItems).ifEmpty { allItems.take(prefs.weekdayRequiredTasks) }

        val requiredToday = repository.getRequiredTaskCount(prefs, now)
        val totalCompleted = completions.size
        val completedSinceRelock = if (prefs.hardModeEnabled && prefs.hardModeRound > 0) {
            (totalCompleted - prefs.hardModeBaselineCompleted).coerceAtLeast(0)
        } else {
            totalCompleted
        }

        val monthlyActive = repository.isMonthlyBonusActive(prefs, now)
        val monthlyClaimedThisMonth = prefs.monthlyRewardClaimedMonth == DateUtils.currentMonthKey(now)
        val totalLimit = repository.computeEffectiveDailyLimitSeconds(prefs, now)
        val remaining = (totalLimit - prefs.screenTimeUsedSeconds).coerceAtLeast(0)

        val recordMap = records.associateBy { it.dateKey }
        val last7 = DateUtils.lastNDates(7, now).map { dateKey ->
            val rec = recordMap[dateKey]
            val isToday = dateKey == today
            DailySummaryPoint(
                dateKey = dateKey,
                shortLabel = DateUtils.shortDayLabel(dateKey),
                dayNumber = DateUtils.dayNumberLabel(dateKey),
                completedTasks = if (isToday) totalCompleted else (rec?.completedTasksCount ?: 0),
                requiredTasks = if (isToday) requiredToday else (rec?.requiredTasksCount ?: prefs.weekdayRequiredTasks),
                screenTimeMinutes = if (isToday) (prefs.screenTimeUsedSeconds / 60) else ((rec?.screenTimeUsedSeconds ?: 0) / 60),
                limitMinutes = if (isToday) (totalLimit / 60) else (((rec?.baseLimitSeconds ?: TaskLockRepository.BASE_DAILY_LIMIT_SECONDS) + (rec?.bonusSeconds ?: 0)) / 60),
                streakQualified = if (isToday) totalCompleted >= requiredToday else (rec?.streakQualified ?: false),
                isToday = isToday,
            )
        }

        return TaskLockUiState(
            isLoading = false,
            todayKey = today,
            headerDateLabel = DateUtils.headerDateLabel(now),
            isWeekend = DateUtils.isWeekend(now),
            isPhoneUnlocked = prefs.isPhoneUnlocked,
            lockMode = prefs.lockMode,
            hardModeEnabled = prefs.hardModeEnabled,
            hardModeRound = prefs.hardModeRound,
            themeMode = prefs.themeMode,
            notificationsEnabled = prefs.notificationsEnabled,
            currentStreak = prefs.currentStreak,
            longestStreak = prefs.longestStreak,
            requiredTasksToday = requiredToday,
            completedTasksToday = totalCompleted,
            completedSinceRelock = completedSinceRelock,
            weekdayRequiredTasks = prefs.weekdayRequiredTasks,
            weekendRequiredTasks = prefs.weekendRequiredTasks,
            baseLimitSeconds = TaskLockRepository.BASE_DAILY_LIMIT_SECONDS,
            monthlyBonusActive = monthlyActive,
            monthlyBonusClaimedThisMonth = monthlyClaimedThisMonth,
            monthlyBonusExpiresAtMillis = prefs.monthlyRewardExpiresAtMillis,
            extraBonusSecondsToday = prefs.extraBonusSecondsToday,
            totalLimitSeconds = totalLimit,
            screenTimeUsedSeconds = prefs.screenTimeUsedSeconds,
            remainingSeconds = remaining,
            claimedMilestoneDays = prefs.claimedMilestoneDays,
            allTasks = allItems,
            todayChecklist = todayChecklist,
            weeklySummary = last7,
            selectedLockedPackages = selectedPackages,
            coachBannerDismissed = prefs.coachBannerDismissed,
        )
    }

    private fun startCountdownLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                when (repository.tickOneSecond()) {
                    TaskLockRepository.TickResult.ExpiredAndLocked -> {
                        val hardMode = uiState.value.hardModeEnabled
                        val msg = if (hardMode) {
                            "Screen time is up. Complete another round of tasks to unlock again."
                        } else {
                            "Daily screen time finished. Apps are paused until tomorrow."
                        }
                        _messages.tryEmit(msg)
                        pushWidgetUpdate()
                    }
                    TaskLockRepository.TickResult.FiveMinutesWarning -> {
                        if (uiState.value.notificationsEnabled) {
                            NotificationHelper.showLowScreenTimeWarning(appContext, 5)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun startWidgetSyncLoop() {
        viewModelScope.launch {
            uiState.collect { state ->
                if (!state.isLoading) {
                    TaskLockWidgetProvider.saveAndRefresh(
                        appContext,
                        TaskLockWidgetProvider.WidgetSnapshot(
                            isUnlocked = state.isPhoneUnlocked,
                            remainingSeconds = state.remainingSeconds,
                            streakDays = state.currentStreak,
                            completedTasks = state.completedSinceRelock,
                            requiredTasks = state.requiredTasksToday,
                        ),
                    )
                }
            }
        }
    }

    private fun pushWidgetUpdate() {
        val state = uiState.value
        TaskLockWidgetProvider.saveAndRefresh(
            appContext,
            TaskLockWidgetProvider.WidgetSnapshot(
                isUnlocked = state.isPhoneUnlocked,
                remainingSeconds = state.remainingSeconds,
                streakDays = state.currentStreak,
                completedTasks = state.completedSinceRelock,
                requiredTasks = state.requiredTasksToday,
            ),
        )
    }

    fun onAppResumed() {
        viewModelScope.launch {
            repository.ensureCurrentDayRolledOver()
            _permissionsTick.value += 1
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val selected = uiState.value.selectedLockedPackages
            _installedApps.value = AppUsageHelper.loadLaunchableApps(appContext, selected)
        }
    }

    fun toggleTask(taskId: Long) {
        viewModelScope.launch {
            val msg = repository.toggleTaskCompletion(taskId)
            if (msg != null) _messages.tryEmit(msg)
        }
    }

    fun saveTaskNote(taskId: Long, note: String) {
        viewModelScope.launch {
            repository.attachProofToTask(taskId, photoPath = null, note = note.trim())
            _messages.tryEmit("Reflection saved and task checked off.")
        }
    }

    fun prepareCameraProof(taskId: Long): Uri {
        val (uri, path) = PhotoProofStorage.createCameraCaptureUri(appContext, taskId)
        _pendingCameraTarget.value = taskId to path
        return uri
    }

    fun onCameraProofResult(success: Boolean) {
        val target = _pendingCameraTarget.value ?: return
        _pendingCameraTarget.value = null
        if (success) {
            viewModelScope.launch {
                repository.attachProofToTask(target.first, photoPath = target.second, note = null)
                _messages.tryEmit("Photo proof saved.")
            }
        } else {
            PhotoProofStorage.deleteProofFile(target.second)
        }
    }

    fun onPickedPhotoProof(taskId: Long, uri: Uri) {
        viewModelScope.launch {
            val savedPath = PhotoProofStorage.copyPickedImageToInternal(appContext, taskId, uri)
            if (savedPath != null) {
                repository.attachProofToTask(taskId, photoPath = savedPath, note = null)
                _messages.tryEmit("Photo proof attached.")
            } else {
                _messages.tryEmit("Could not attach that photo.")
            }
        }
    }

    fun removePhotoProof(taskId: Long) {
        viewModelScope.launch {
            repository.removePhotoProof(taskId)
            _messages.tryEmit("Photo proof removed.")
        }
    }

    fun unlockPhone() {
        viewModelScope.launch {
            val success = repository.unlockPhone()
            if (success) {
                _messages.tryEmit("Phone unlocked. Enjoy your mindful screen time!")
            } else {
                _messages.tryEmit("Finish ${uiState.value.tasksRemainingToUnlock} more task(s) to unlock.")
            }
        }
    }

    fun lockPhoneNow() {
        viewModelScope.launch {
            repository.lockPhoneNow()
            _messages.tryEmit("Focus lock enabled.")
        }
    }

    fun claimMonthlyReward(durationOption: BonusDurationOption) {
        viewModelScope.launch {
            val claimed = repository.claimMonthlyBonus(durationOption)
            if (claimed) {
                _messages.tryEmit("+30 temporary minutes active (${durationOption.label.lowercase()}).")
            } else {
                _messages.tryEmit("This month’s temporary reward has already been claimed.")
            }
        }
    }

    fun addCustomTask(
        title: String,
        category: TaskCategory,
        durationHint: String,
        supportsPhotoProof: Boolean,
        requiresNote: Boolean,
        pinToToday: Boolean,
    ) {
        viewModelScope.launch {
            val id = repository.addCustomTask(title, category, durationHint, supportsPhotoProof, requiresNote, pinToToday)
            if (id > 0L) {
                _messages.tryEmit("Custom task added.")
            }
        }
    }

    fun deleteCustomTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteCustomTask(taskId)
            _messages.tryEmit("Custom task removed.")
        }
    }

    fun togglePinToToday(taskId: Long, currentlyPinned: Boolean) {
        viewModelScope.launch {
            if (currentlyPinned) {
                repository.unpinTaskFromToday(taskId)
                _messages.tryEmit("Removed from today’s list.")
            } else {
                repository.pinTaskToToday(taskId)
                _messages.tryEmit("Added to today’s list.")
            }
        }
    }

    fun setLockMode(mode: LockMode) {
        viewModelScope.launch { repository.setLockMode(mode) }
    }

    fun toggleLockedApp(app: InstalledAppInfo, selected: Boolean) {
        viewModelScope.launch { repository.toggleLockedApp(app.packageName, app.label, selected) }
    }

    fun setWeekdayRequiredTasks(count: Int) {
        viewModelScope.launch { repository.setWeekdayRequiredTasks(count) }
    }

    fun setWeekendRequiredTasks(count: Int) {
        viewModelScope.launch { repository.setWeekendRequiredTasks(count) }
    }

    fun setHardModeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHardModeEnabled(enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun sendGentleReminderNow() {
        val state = uiState.value
        val remaining = state.tasksRemainingToUnlock.coerceAtLeast(1)
        NotificationHelper.showGentleReminder(appContext, remaining, state.currentStreak)
        _messages.tryEmit("Gentle reminder sent.")
    }

    fun dismissCoachBanner() {
        viewModelScope.launch { repository.dismissCoachBanner() }
    }
}

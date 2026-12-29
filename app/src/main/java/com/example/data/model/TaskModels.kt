package com.example.data.model

enum class TaskCategory(val label: String) {
    MOVEMENT("Movement"),
    MIND("Mind"),
    HYDRATION("Hydration"),
    ROUTINE("Routine"),
    SOCIAL("Social"),
    LEARNING("Learning"),
    CUSTOM("Custom");

    companion object {
        fun fromName(name: String): TaskCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ROUTINE
    }
}

enum class LockMode(val label: String, val subtitle: String) {
    ALL_APPS("Lock All Apps", "Pause every app except TaskLock until tasks are done"),
    SELECTED_APPS("Lock Selected Apps", "Pause only the distracting apps you choose");

    companion object {
        fun fromName(name: String): LockMode =
            entries.firstOrNull { it.name == name } ?: ALL_APPS
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String): AppThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class BonusDurationOption(val label: String, val durationMillis: Long) {
    ONE_HOUR("Next 1 hour", 60L * 60L * 1000L),
    TWO_HOURS("Next 2 hours", 2L * 60L * 60L * 1000L),
    FULL_DAY("Rest of today", 0L);

    companion object {
        fun fromName(name: String): BonusDurationOption =
            entries.firstOrNull { it.name == name } ?: FULL_DAY
    }
}

data class StreakMilestone(
    val days: Int,
    val title: String,
    val bonusMinutes: Int,
)

val STREAK_MILESTONES = listOf(
    StreakMilestone(days = 3, title = "Momentum Builder", bonusMinutes = 5),
    StreakMilestone(days = 7, title = "One Strong Week", bonusMinutes = 10),
    StreakMilestone(days = 14, title = "Two-Week Rhythm", bonusMinutes = 15),
    StreakMilestone(days = 30, title = "Habit Master", bonusMinutes = 20),
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSelected: Boolean = false,
)

package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val durationHint: String,
    val isCustom: Boolean = false,
    val supportsPhotoProof: Boolean = false,
    val requiresNote: Boolean = false,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "task_completions",
    primaryKeys = ["dateKey", "taskId"],
)
data class TaskCompletionEntity(
    val dateKey: String,
    val taskId: Long,
    val completedAtMillis: Long,
    val photoPath: String? = null,
    val note: String? = null,
)

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val dateKey: String,
    val requiredTasksCount: Int,
    val completedTasksCount: Int,
    val screenTimeUsedSeconds: Int,
    val baseLimitSeconds: Int,
    val bonusSeconds: Int,
    val wasUnlocked: Boolean,
    val streakQualified: Boolean,
)

@Entity(tableName = "locked_apps")
data class LockedAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
)

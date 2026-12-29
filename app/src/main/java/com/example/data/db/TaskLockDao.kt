package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskLockDao {

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY isCustom DESC, sortOrder ASC, id ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun getTaskCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTasksIgnore(tasks: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Query("DELETE FROM tasks WHERE id = :taskId AND isCustom = 1")
    suspend fun deleteCustomTask(taskId: Long)

    // Completions
    @Query("SELECT * FROM task_completions WHERE dateKey = :dateKey")
    fun observeCompletionsForDate(dateKey: String): Flow<List<TaskCompletionEntity>>

    @Query("SELECT * FROM task_completions WHERE dateKey = :dateKey")
    suspend fun getCompletionsForDateOnce(dateKey: String): List<TaskCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: TaskCompletionEntity)

    @Query("DELETE FROM task_completions WHERE dateKey = :dateKey AND taskId = :taskId")
    suspend fun deleteCompletion(dateKey: String, taskId: Long)

    @Query("DELETE FROM task_completions WHERE dateKey = :dateKey")
    suspend fun clearCompletionsForDate(dateKey: String)

    // Daily records (for weekly summary & streak history)
    @Query("SELECT * FROM daily_records ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentDailyRecords(limit: Int = 14): Flow<List<DailyRecordEntity>>

    @Query("SELECT * FROM daily_records WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyRecord(dateKey: String): DailyRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyRecord(record: DailyRecordEntity)

    // Locked Apps (Selected Apps Mode)
    @Query("SELECT * FROM locked_apps ORDER BY label ASC")
    fun observeLockedApps(): Flow<List<LockedAppEntity>>

    @Query("SELECT * FROM locked_apps ORDER BY label ASC")
    suspend fun getLockedAppsOnce(): List<LockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLockedApp(app: LockedAppEntity)

    @Query("DELETE FROM locked_apps WHERE packageName = :packageName")
    suspend fun deleteLockedApp(packageName: String)
}

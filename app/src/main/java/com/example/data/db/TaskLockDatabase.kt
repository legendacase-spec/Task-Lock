package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        TaskCompletionEntity::class,
        DailyRecordEntity::class,
        LockedAppEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TaskLockDatabase : RoomDatabase() {
    abstract fun taskLockDao(): TaskLockDao

    companion object {
        @Volatile
        private var INSTANCE: TaskLockDatabase? = null

        fun getInstance(context: Context): TaskLockDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaskLockDatabase::class.java,
                    "tasklock.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

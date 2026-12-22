package com.pulseroutines.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [RoutineEntity::class, ExecutionLogEntity::class, ChangeHistoryEntity::class],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PulseDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun logDao(): ExecutionLogDao
    abstract fun changeHistoryDao(): ChangeHistoryDao

    companion object {
        @Volatile
        private var instance: PulseDatabase? = null

        fun getInstance(context: Context): PulseDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseDatabase::class.java,
                    "pulseroutines.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}

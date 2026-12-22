package com.pulseroutines.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "execution_logs",
    indices = [Index("timestampMillis")]
)
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val routineName: String,
    val triggerLabel: String,
    val summary: String,
    val isSuccess: Boolean,
    val timestampMillis: Long
)

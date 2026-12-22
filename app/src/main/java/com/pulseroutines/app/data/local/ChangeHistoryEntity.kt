package com.pulseroutines.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Records every user change (CREATED, EDITED, TOGGLED, DELETED) with full
 * serialized before/after snapshots so any change can be undone in one tap.
 */
@Entity(
    tableName = "change_history",
    indices = [Index("timestampMillis")]
)
data class ChangeHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val routineId: Long,
    val routineName: String,
    /** CREATED | EDITED | TOGGLED | DELETED | IMPORTED */
    val changeType: String,
    val summary: String,
    val beforeSnapshotJson: String,
    val afterSnapshotJson: String,
    val isUndone: Boolean = false,
    val timestampMillis: Long
)

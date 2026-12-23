package com.pulseroutines.app.focusin.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pulseroutines.app.focusin.domain.BlockRule
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "focus_block_rules")
data class BlockRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val blockedPackages: Set<String>,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeek: Set<Int>,
    val isEnabled: Boolean,
    val strictMode: Boolean,
    val allowFiveMinBypass: Boolean = false,
    val bypassUsedForWindowStart: Long = 0L,
    val bypassUntilMillis: Long = 0L,
    val blockedSystemFeatures: Set<String> = emptySet(),
    val createdAtMillis: Long
) {
    fun toDomain(): BlockRule = BlockRule(
        id = id,
        name = name,
        blockedPackages = blockedPackages,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        daysOfWeek = daysOfWeek,
        isEnabled = isEnabled,
        strictMode = strictMode,
        allowFiveMinBypass = allowFiveMinBypass,
        bypassUsedForWindowStart = bypassUsedForWindowStart,
        bypassUntilMillis = bypassUntilMillis,
        blockedSystemFeatures = blockedSystemFeatures,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(rule: BlockRule): BlockRuleEntity = BlockRuleEntity(
            id = rule.id,
            name = rule.name.trim(),
            blockedPackages = rule.blockedPackages,
            startMinuteOfDay = rule.startMinuteOfDay,
            endMinuteOfDay = rule.endMinuteOfDay,
            daysOfWeek = rule.daysOfWeek,
            isEnabled = rule.isEnabled,
            strictMode = rule.strictMode,
            allowFiveMinBypass = rule.allowFiveMinBypass,
            bypassUsedForWindowStart = rule.bypassUsedForWindowStart,
            bypassUntilMillis = rule.bypassUntilMillis,
            blockedSystemFeatures = rule.blockedSystemFeatures,
            createdAtMillis = rule.createdAtMillis
        )
    }
}

@Entity(tableName = "focus_block_attempts")
data class BlockAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val ruleName: String,
    val reason: String,
    val timestampMillis: Long
)

class FocusConverters {
    @TypeConverter
    fun fromStringSet(set: Set<String>): String = set.joinToString(",")

    @TypeConverter
    fun toStringSet(raw: String): Set<String> =
        if (raw.isBlank()) emptySet() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    @TypeConverter
    fun fromIntSet(set: Set<Int>): String = set.sorted().joinToString(",")

    @TypeConverter
    fun toIntSet(raw: String): Set<Int> =
        if (raw.isBlank()) emptySet() else raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
}

@Dao
interface BlockRuleDao {
    @Query("SELECT * FROM focus_block_rules ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<BlockRuleEntity>>

    @Query("SELECT * FROM focus_block_rules ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<BlockRuleEntity>

    @Query("SELECT * FROM focus_block_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BlockRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BlockRuleEntity): Long

    @Update
    suspend fun update(entity: BlockRuleEntity)

    @Query(
        "UPDATE focus_block_rules SET bypassUsedForWindowStart = :windowStart, bypassUntilMillis = :untilMillis WHERE id = :id"
    )
    suspend fun updateBypass(id: Long, windowStart: Long, untilMillis: Long)

    @Delete
    suspend fun delete(entity: BlockRuleEntity)
}

@Dao
interface BlockAttemptDao {
    @Query("SELECT COUNT(*) FROM focus_block_attempts WHERE timestampMillis >= :sinceMillis")
    fun observeCountSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT * FROM focus_block_attempts ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<BlockAttemptEntity>>

    @Insert
    suspend fun insert(entity: BlockAttemptEntity)
}

@Database(
    entities = [BlockRuleEntity::class, BlockAttemptEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(FocusConverters::class)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun ruleDao(): BlockRuleDao
    abstract fun attemptDao(): BlockAttemptDao

    companion object {
        @Volatile
        private var INSTANCE: FocusDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE focus_block_rules ADD COLUMN allowFiveMinBypass INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE focus_block_rules ADD COLUMN bypassUsedForWindowStart INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE focus_block_rules ADD COLUMN bypassUntilMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE focus_block_rules ADD COLUMN blockedSystemFeatures TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): FocusDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusDatabase::class.java,
                    "focus_in.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

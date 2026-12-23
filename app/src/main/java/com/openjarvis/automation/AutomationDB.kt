package com.openjarvis.automation

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

@Entity(tableName = "automations")
data class AutomationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val command: String,
    val scheduleType: String,
    val scheduleHour: Int = 0,
    val scheduleMinute: Int = 0,
    val scheduleDayOfWeek: Int = 0,
    val scheduleIntervalMs: Long = 0,
    @ColumnInfo(defaultValue = "0") val scheduleAtMs: Long = 0,
    val enabled: Boolean = true,
    val lastRun: Long? = null,
    val lastResult: String? = null,
    val runCount: Int = 0
)

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations ORDER BY name")
    suspend fun getAll(): List<AutomationEntity>
    
    @Query("SELECT * FROM automations WHERE id = :id")
    suspend fun getById(id: String): AutomationEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(automation: AutomationEntity)
    
    @Update
    suspend fun update(automation: AutomationEntity)
    
    @Query("DELETE FROM automations WHERE id = :id")
    suspend fun delete(id: String)
}

fun AutomationManager.Automation.toEntity(): AutomationEntity {
    val scheduleType: String
    val hour: Int
    val minute: Int
    val dayOfWeek: Int
    val intervalMs: Long
    val atMs: Long
    when (val value = schedule) {
        is AutomationManager.AutomationSchedule.Daily -> {
            scheduleType = "DAILY"; hour = value.hour; minute = value.minute
            dayOfWeek = 0; intervalMs = 0L; atMs = 0L
        }
        is AutomationManager.AutomationSchedule.Weekly -> {
            scheduleType = "WEEKLY"; hour = value.hour; minute = value.minute
            dayOfWeek = value.dayOfWeek; intervalMs = 0L; atMs = 0L
        }
        is AutomationManager.AutomationSchedule.Interval -> {
            scheduleType = "INTERVAL"; hour = 0; minute = 0
            dayOfWeek = 0; intervalMs = value.intervalMs; atMs = 0L
        }
        is AutomationManager.AutomationSchedule.Once -> {
            scheduleType = "ONCE"; hour = 0; minute = 0
            dayOfWeek = 0; intervalMs = 0L; atMs = value.atMs
        }
    }
    return AutomationEntity(
        id = id, name = name, command = command, scheduleType = scheduleType,
        scheduleHour = hour, scheduleMinute = minute, scheduleDayOfWeek = dayOfWeek,
        scheduleIntervalMs = intervalMs, scheduleAtMs = atMs, enabled = enabled,
        lastRun = lastRun, lastResult = lastResult, runCount = runCount
    )
}

fun AutomationEntity.toAutomation(): AutomationManager.Automation {
    val schedule = when (scheduleType.uppercase()) {
        "DAILY" -> AutomationManager.AutomationSchedule.Daily(scheduleHour, scheduleMinute)
        "WEEKLY" -> AutomationManager.AutomationSchedule.Weekly(scheduleDayOfWeek, scheduleHour, scheduleMinute)
        "INTERVAL" -> AutomationManager.AutomationSchedule.Interval(scheduleIntervalMs)
        "ONCE" -> AutomationManager.AutomationSchedule.Once(scheduleAtMs)
        else -> throw IllegalStateException("Unknown automation schedule type: $scheduleType")
    }
    return AutomationManager.Automation(
        id = id, name = name, command = command, schedule = schedule, enabled = enabled,
        lastRun = lastRun, lastResult = lastResult, runCount = runCount
    )
}

@Database(entities = [AutomationEntity::class], version = 2)
abstract class AutomationDB : RoomDatabase() {
    abstract fun automationDao(): AutomationDao
    
    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE automations ADD COLUMN scheduleAtMs INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        @Volatile private var INSTANCE: AutomationDB? = null
        
        fun getInstance(context: Context): AutomationDB {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AutomationDB::class.java,
                    "automations.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}

class AutomationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        val id = inputData.getString("automation_id") ?: return Result.failure()
        val command = inputData.getString("automation_command") ?: return Result.failure()
        
        return try {
            val db = AutomationDB.getInstance(applicationContext)
            val dao = db.automationDao()
            
            val automation = dao.getById(id)?.toAutomation() ?: return Result.failure()
            
            kotlinx.coroutines.delay(2000)
            
            val updated = automation.copy(
                lastRun = System.currentTimeMillis(),
                lastResult = "success",
                runCount = automation.runCount + 1
            )
            dao.update(updated.toEntity())
            
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}
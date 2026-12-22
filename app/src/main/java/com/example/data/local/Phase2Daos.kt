package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ManagedAppDao {
    @Query("SELECT * FROM managed_apps ORDER BY appLabel ASC")
    fun observeAll(): Flow<List<ManagedAppEntity>>

    @Query("SELECT * FROM managed_apps")
    suspend fun getAll(): List<ManagedAppEntity>

    @Query("SELECT * FROM managed_apps WHERE isSuspendedByHaya = 1")
    suspend fun getSuspendedByHaya(): List<ManagedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<ManagedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: ManagedAppEntity)

    @Query("DELETE FROM managed_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface AppTimeLimitDao {
    @Query("SELECT * FROM app_time_limits ORDER BY appLabel ASC")
    fun observeAll(): Flow<List<AppTimeLimitEntity>>

    @Query("SELECT * FROM app_time_limits")
    suspend fun getAll(): List<AppTimeLimitEntity>

    @Query("SELECT * FROM app_time_limits WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppTimeLimitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(limit: AppTimeLimitEntity)

    @Query("DELETE FROM app_time_limits WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("UPDATE app_time_limits SET todayUsageMillis = 0, isLimitSuspended = 0, lastResetDateIso = :dateIso, updatedAtMillis = :nowMillis")
    suspend fun resetAllForNewDay(dateIso: String, nowMillis: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE status = 'ACTIVE' ORDER BY startTimeMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<FocusSessionEntity?>

    @Query("SELECT * FROM focus_sessions WHERE status = 'ACTIVE' ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getActiveSession(): FocusSessionEntity?

    @Query("SELECT * FROM focus_sessions ORDER BY createdAtMillis DESC LIMIT 30")
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("UPDATE focus_sessions SET status = :status, strictLockActive = :strictLockActive WHERE id = :sessionId")
    suspend fun updateSessionStatus(sessionId: Long, status: String, strictLockActive: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionPackages(packages: List<FocusSessionPackageEntity>)

    @Query("SELECT * FROM focus_session_packages WHERE sessionId = :sessionId")
    suspend fun getPackagesForSession(sessionId: Long): List<FocusSessionPackageEntity>

    @Query("SELECT * FROM focus_session_packages WHERE sessionId = :sessionId")
    fun observePackagesForSession(sessionId: Long): Flow<List<FocusSessionPackageEntity>>
}

@Dao
interface ScheduledRestrictionDao {
    @Query("SELECT * FROM scheduled_restrictions ORDER BY startMinuteOfDay ASC, title ASC")
    fun observeAll(): Flow<List<ScheduledRestrictionEntity>>

    @Query("SELECT * FROM scheduled_restrictions")
    suspend fun getAll(): List<ScheduledRestrictionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: ScheduledRestrictionEntity): Long

    @Query("UPDATE scheduled_restrictions SET isEnabled = :enabled, updatedAtMillis = :nowMillis WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, nowMillis: Long)

    @Query("UPDATE scheduled_restrictions SET isCurrentlyActive = :active, updatedAtMillis = :nowMillis WHERE id = :id")
    suspend fun setCurrentlyActive(id: Long, active: Boolean, nowMillis: Long)

    @Query("DELETE FROM scheduled_restrictions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RestrictionHistoryDao {
    @Query("SELECT * FROM restriction_history ORDER BY timestampMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<RestrictionHistoryEntity>>

    @Insert
    suspend fun insert(entry: RestrictionHistoryEntity): Long

    @Query("DELETE FROM restriction_history")
    suspend fun clearAll()
}

@Dao
interface SelfProtectionDao {
    @Query("SELECT * FROM self_protection_state WHERE id = 1 LIMIT 1")
    fun observe(): Flow<SelfProtectionEntity?>

    @Query("SELECT * FROM self_protection_state WHERE id = 1 LIMIT 1")
    suspend fun get(): SelfProtectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: SelfProtectionEntity)
}

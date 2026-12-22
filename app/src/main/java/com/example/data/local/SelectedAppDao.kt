package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SelectedAppDao {
    @Query("SELECT * FROM selected_apps ORDER BY appLabel ASC")
    fun observeSelectedApps(): Flow<List<SelectedAppEntity>>

    @Query("SELECT packageName FROM selected_apps")
    fun observeSelectedPackages(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM selected_apps")
    fun observeSelectedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApps(apps: List<SelectedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApp(app: SelectedAppEntity)

    @Query("DELETE FROM selected_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM selected_apps")
    suspend fun clearAll()
}

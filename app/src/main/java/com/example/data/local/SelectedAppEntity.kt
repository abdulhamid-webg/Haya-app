package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing an installed application selected by the user
 * as part of the Phase 1 foundation for future Phase 2 limits & Focus Mode rules.
 */
@Entity(tableName = "selected_apps")
data class SelectedAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val isSystemApp: Boolean,
    val selectedAtMillis: Long = System.currentTimeMillis()
)

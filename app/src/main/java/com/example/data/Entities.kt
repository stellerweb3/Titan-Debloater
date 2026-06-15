package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rollback_items")
data class RollbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val disabledAt: Long = System.currentTimeMillis(),
    val status: String, // "DISABLED", "UNINSTALLED", "ACTIVE"
    val riskCategory: String, // "SAFE", "CAUTION", "CRITICAL"
    val isSystem: Boolean,
    val notes: String = ""
)

@Entity(tableName = "backup_snapshots")
data class BackupSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val snapshotName: String,
    val createdAt: Long = System.currentTimeMillis(),
    val disabledPackagesJson: String, // List of packageNames disabled in this backup
    val appCount: Int
)

@Entity(tableName = "debloat_profiles")
data class DebloatProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String = "",
    val packageNamesJson: String, // comma-separated package names, e.g. "package1,package2"
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)


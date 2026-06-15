package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RollbackDao {
    @Query("SELECT * FROM rollback_items ORDER BY disabledAt DESC")
    fun getAllRollbackItems(): Flow<List<RollbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRollbackItem(item: RollbackEntity)

    @Update
    suspend fun updateRollbackItem(item: RollbackEntity)

    @Delete
    suspend fun deleteRollbackItem(item: RollbackEntity)

    @Query("SELECT * FROM rollback_items WHERE packageName = :packageName LIMIT 1")
    suspend fun getRollbackByPackage(packageName: String): RollbackEntity?

    @Query("DELETE FROM rollback_items")
    suspend fun clearAll()
}

@Dao
interface BackupDao {
    @Query("SELECT * FROM backup_snapshots ORDER BY createdAt DESC")
    fun getAllSnapshots(): Flow<List<BackupSnapshot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: BackupSnapshot)

    @Delete
    suspend fun deleteSnapshot(snapshot: BackupSnapshot)

    @Query("DELETE FROM backup_snapshots")
    suspend fun clearAll()
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM debloat_profiles ORDER BY isPreset DESC, createdAt DESC")
    fun getAllProfiles(): Flow<List<DebloatProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: DebloatProfile)

    @Update
    suspend fun updateProfile(profile: DebloatProfile)

    @Delete
    suspend fun deleteProfile(profile: DebloatProfile)

    @Query("SELECT COUNT(*) FROM debloat_profiles")
    suspend fun getProfilesCount(): Int

    @Query("DELETE FROM debloat_profiles WHERE isPreset = 0")
    suspend fun clearCustomProfiles()
}


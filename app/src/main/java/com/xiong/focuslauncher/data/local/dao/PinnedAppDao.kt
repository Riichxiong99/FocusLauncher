package com.xiong.focuslauncher.data.local.dao

import androidx.room.*
import com.xiong.focuslauncher.data.local.entity.PinnedApp
import kotlinx.coroutines.flow.Flow

@Dao
interface PinnedAppDao {
    @Query("SELECT * FROM pinned_apps")
    fun getAll(): Flow<List<PinnedApp>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pinnedApp: PinnedApp)

    @Delete
    suspend fun delete(pinnedApp: PinnedApp)
}

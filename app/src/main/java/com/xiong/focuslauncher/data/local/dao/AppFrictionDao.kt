package com.xiong.focuslauncher.data.local.dao

import androidx.room.*
import com.xiong.focuslauncher.data.local.entity.AppFriction
import com.xiong.focuslauncher.data.local.entity.FrictionType
import kotlinx.coroutines.flow.Flow

@Dao
interface AppFrictionDao {
    @Query("SELECT * FROM app_friction")
    fun getAllFriction(): Flow<List<AppFriction>>

    @Query("SELECT * FROM app_friction WHERE packageName = :packageName AND userSerial = :userSerial")
    suspend fun getFriction(packageName: String, userSerial: Long): AppFriction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(friction: AppFriction)

    @Update
    suspend fun update(friction: AppFriction)

    @Query("UPDATE app_friction SET frictionType = :type WHERE packageName = :packageName AND userSerial = :userSerial")
    suspend fun updateFrictionType(packageName: String, userSerial: Long, type: FrictionType)

    @Delete
    suspend fun delete(friction: AppFriction)
}

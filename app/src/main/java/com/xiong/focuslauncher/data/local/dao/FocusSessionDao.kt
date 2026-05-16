package com.xiong.focuslauncher.data.local.dao

import androidx.room.*
import com.xiong.focuslauncher.data.local.entity.FocusSession
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    fun getActiveSession(): Flow<FocusSession?>

    @Query("SELECT * FROM focus_sessions WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): FocusSession?

    @Insert
    suspend fun insert(session: FocusSession): Long

    @Update
    suspend fun update(session: FocusSession)

    @Query("UPDATE focus_sessions SET isActive = 0, completedSuccessfully = :completed WHERE id = :sessionId")
    suspend fun endSession(sessionId: Long, completed: Boolean)
}

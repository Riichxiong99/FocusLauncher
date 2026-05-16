package com.xiong.focuslauncher.data.repository

import com.xiong.focuslauncher.data.local.AppDatabase
import com.xiong.focuslauncher.data.local.entity.FocusSession
import kotlinx.coroutines.flow.Flow

class FocusRepository(database: AppDatabase) {

    private val sessionDao = database.focusSessionDao()

    fun getAllSessions(): Flow<List<FocusSession>> = sessionDao.getAllSessions()

    fun getActiveSession(): Flow<FocusSession?> = sessionDao.getActiveSession()

    suspend fun getActiveSessionOnce(): FocusSession? = sessionDao.getActiveSessionOnce()

    suspend fun startFocusSession(
        durationMinutes: Int,
        blockedApps: List<String>,
        strictMode: Boolean = false
    ): Long {
        sessionDao.getActiveSessionOnce()?.let { active ->
            sessionDao.endSession(active.id, completed = false)
        }
        val currentTime = System.currentTimeMillis()
        val session = FocusSession(
            startTime = currentTime,
            endTime = currentTime + (durationMinutes * 60 * 1000),
            durationMinutes = durationMinutes,
            blockedApps = blockedApps,
            isActive = true,
            strictMode = strictMode
        )
        return sessionDao.insert(session)
    }

    suspend fun endSession(sessionId: Long, completed: Boolean) {
        sessionDao.endSession(sessionId, completed)
    }

    suspend fun updateSession(session: FocusSession) {
        sessionDao.update(session)
    }
}

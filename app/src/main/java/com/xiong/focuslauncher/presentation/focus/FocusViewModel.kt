package com.xiong.focuslauncher.presentation.focus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xiong.focuslauncher.data.local.AppDatabase
import com.xiong.focuslauncher.data.local.entity.FocusSession
import com.xiong.focuslauncher.data.repository.FocusRepository
import com.xiong.focuslauncher.domain.model.AppInfo
import com.xiong.focuslauncher.service.FocusMonitorService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = FocusRepository(database)

    private val _activeSession = MutableStateFlow<FocusSession?>(null)
    val activeSession: StateFlow<FocusSession?> = _activeSession.asStateFlow()

    private val _remainingTime = MutableStateFlow(0L)
    val remainingTime: StateFlow<Long> = _remainingTime.asStateFlow()

    private val _selectedApps = MutableStateFlow<Set<AppInfo>>(emptySet())
    val selectedApps: StateFlow<Set<AppInfo>> = _selectedApps.asStateFlow()

    private var timerJob: Job? = null

    init {
        observeActiveSession()
    }

    private fun observeActiveSession() {
        viewModelScope.launch {
            repository.getActiveSession().collect { session ->
                _activeSession.value = session
                if (session != null && session.isActive) {
                    startTimer(session.endTime)
                } else {
                    timerJob?.cancel()
                    _remainingTime.value = 0
                }
            }
        }
    }

    private fun startTimer(endTime: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val remaining = endTime - System.currentTimeMillis()
                if (remaining <= 0) {
                    _activeSession.value?.let { session ->
                        repository.endSession(session.id, completed = true)
                    }
                    _remainingTime.value = 0
                    break
                }
                _remainingTime.value = remaining
                delay(1000)
            }
        }
    }

    fun toggleAppSelection(app: AppInfo) {
        val current = _selectedApps.value.toMutableSet()
        if (current.contains(app)) {
            current.remove(app)
        } else {
            current.add(app)
        }
        _selectedApps.value = current
    }

    fun selectAllApps(apps: List<AppInfo>) {
        _selectedApps.value = apps.toSet()
    }

    fun deselectAllApps() {
        _selectedApps.value = emptySet()
    }

    fun startFocusSession(durationMinutes: Int) {
        viewModelScope.launch {
            if (_selectedApps.value.isEmpty()) return@launch

            val blockedApps = _selectedApps.value.map { app ->
                "${app.packageName}:${app.userSerial}"
            }

            val strictMode = getApplication<Application>()
                .getSharedPreferences("focus_launcher_prefs", android.content.Context.MODE_PRIVATE)
                .getBoolean("strict_mode_enabled", false)

            repository.startFocusSession(
                durationMinutes = durationMinutes,
                blockedApps = blockedApps,
                strictMode = strictMode
            )

            FocusMonitorService.start(getApplication())
        }
    }

    fun formatTime(milliseconds: Long): String {
        val totalSeconds = milliseconds / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return if (hours > 0) {
            String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.ROOT,"%d:%02d", minutes, seconds)
        }
    }
}

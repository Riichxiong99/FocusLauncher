package com.xiong.focuslauncher.presentation.stats

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _unlockCountToday = MutableStateFlow(0)
    val unlockCountToday: StateFlow<Int> = _unlockCountToday.asStateFlow()

    private val _screenTimeToday = MutableStateFlow(0L)
    val screenTimeToday: StateFlow<Long> = _screenTimeToday.asStateFlow()

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) loadStats()
        }
    }

    init {
        loadStats()
        application.registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT))
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().unregisterReceiver(unlockReceiver)
    }

    fun loadStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val appOps = context.getSystemService(AppOpsManager::class.java)
            val granted = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            ) == AppOpsManager.MODE_ALLOWED
            _hasPermission.value = granted
            if (!granted) return@launch

            val usageStats = context.getSystemService(UsageStatsManager::class.java)
            val startOfDay = startOfDayMillis()
            val now = System.currentTimeMillis()

            // Single event pass covers both screen time and unlock count
            val eventStream = usageStats.queryEvents(startOfDay, now)
            val event = UsageEvents.Event()
            val foregroundStart = mutableMapOf<String, Long>()
            var totalMs = 0L
            var unlockCount = 0
            while (eventStream.hasNextEvent()) {
                eventStream.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND ->
                        foregroundStart[event.packageName] = event.timeStamp
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val start = foregroundStart.remove(event.packageName)
                        if (start != null) totalMs += event.timeStamp - start
                    }
                    else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                        event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN
                    ) unlockCount++
                }
            }
            // Add time for any app still in the foreground right now
            foregroundStart.values.forEach { start -> totalMs += now - start }
            _screenTimeToday.value = totalMs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                _unlockCountToday.value = unlockCount
            }
        }
    }

    private fun startOfDayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}

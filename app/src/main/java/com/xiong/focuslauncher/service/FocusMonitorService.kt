package com.xiong.focuslauncher.service

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.xiong.focuslauncher.MainActivity
import com.xiong.focuslauncher.R
import com.xiong.focuslauncher.data.local.AppDatabase
import com.xiong.focuslauncher.data.repository.FocusRepository
import com.xiong.focuslauncher.presentation.blocking.BlockingActivity
import com.xiong.focuslauncher.data.local.entity.FocusSession
import com.xiong.focuslauncher.util.RootUtils
import kotlinx.coroutines.*

class FocusMonitorService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private lateinit var repository: FocusRepository
    private var monitoringJob: Job? = null
    private var currentBlockedApps: Set<String> = emptySet()
    private var lastKnownStrictSession: FocusSession? = null

    companion object {
        const val CHANNEL_ID = "focus_monitor_channel"
        const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            val intent = Intent(context, FocusMonitorService::class.java)
            context.startForegroundService(intent)
        }

    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val database = AppDatabase.getDatabase(applicationContext)
        repository = FocusRepository(database)

        startForeground(NOTIFICATION_ID, createNotification("Monitoring focus session..."))

        startMonitoring()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Focus Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Monitors and blocks apps during focus sessions"
        }

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun createNotification(text: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Focus Mode Active")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun startMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = serviceScope.launch {
            var seenSessionId: Long = -1
            repository.getActiveSession().collect { session ->
                if (session != null && session.isActive) {
                    if (session.strictMode && session.id != seenSessionId) {
                        lastKnownStrictSession = session
                        withContext(Dispatchers.IO) { disablePackagesViaRoot(session, enable = false) }
                    }
                    seenSessionId = session.id
                    currentBlockedApps = session.blockedApps.map { it.substringBefore(":") }.toSet()

                    monitorAppLaunches(session.endTime)

                    val strictSession = lastKnownStrictSession
                    if (strictSession != null) {
                        withContext(Dispatchers.IO) { disablePackagesViaRoot(strictSession, enable = true) }
                        lastKnownStrictSession = null
                    }
                    repository.endSession(session.id, completed = true)
                } else {
                    currentBlockedApps = emptySet()
                    stopSelf()
                }
            }
        }
    }

    private suspend fun monitorAppLaunches(endTime: Long) {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        var lastCheckTime = System.currentTimeMillis()

        while (currentBlockedApps.isNotEmpty()) {
            delay(1000)

            if (System.currentTimeMillis() >= endTime) {
                currentBlockedApps = emptySet()
                break
            }

            val currentTime = System.currentTimeMillis()
            val events = usageStatsManager.queryEvents(lastCheckTime, currentTime)

            while (events.hasNextEvent()) {
                val event = UsageEvents.Event()
                events.getNextEvent(event)

                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    val packageName = event.packageName

                    if (currentBlockedApps.contains(packageName)) {
                        withContext(Dispatchers.Main) {
                            showBlockingDialog(packageName)
                        }
                    }
                }
            }

            lastCheckTime = currentTime
        }
    }

    private fun disablePackagesViaRoot(session: FocusSession, enable: Boolean) {
        for (entry in session.blockedApps) {
            val parts = entry.split(":")
            if (parts.size != 2) continue
            val pkg = parts[0]
            val serial = parts[1].toLongOrNull() ?: continue
            // Work profile apps (non-zero serial) are not supported via root disable
            if (serial != 0L) continue
            val cmd = if (enable) "pm enable --user 0 $pkg"
                      else "pm disable-user --user 0 $pkg"
            RootUtils.runAsRoot(cmd)
        }
    }

    private fun showBlockingDialog(packageName: String) {
        val intent = Intent(this, BlockingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("blocked_package", packageName)
        }
        startActivity(intent)

        // Return to home screen immediately
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitoringJob?.cancel()
        val strictSession = lastKnownStrictSession
        if (strictSession != null) {
            runBlocking(Dispatchers.IO) { disablePackagesViaRoot(strictSession, enable = true) }
            lastKnownStrictSession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }
}

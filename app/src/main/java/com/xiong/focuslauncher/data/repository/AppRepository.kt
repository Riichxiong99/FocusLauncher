package com.xiong.focuslauncher.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import com.xiong.focuslauncher.domain.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    companion object {
        @Volatile private var cache: List<AppInfo>? = null
        private val mutex = Mutex()
        private var callbackRegistered = false

        fun invalidateCache() { cache = null }
    }

    init {
        if (!callbackRegistered) {
            callbackRegistered = true
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val handler = Handler(Looper.getMainLooper())
            launcherApps.registerCallback(object : LauncherApps.Callback() {
                override fun onPackageAdded(packageName: String, user: UserHandle) = invalidateCache()
                override fun onPackageRemoved(packageName: String, user: UserHandle) = invalidateCache()
                override fun onPackageChanged(packageName: String, user: UserHandle) = invalidateCache()
                override fun onPackagesAvailable(packageNames: Array<String>, user: UserHandle, replacing: Boolean) = invalidateCache()
                override fun onPackagesUnavailable(packageNames: Array<String>, user: UserHandle, replacing: Boolean) = invalidateCache()
            }, handler)
        }
    }

    suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        cache?.let { return@withContext it }
        mutex.withLock {
            cache?.let { return@withLock it }
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val userManager = context.getSystemService(UserManager::class.java)
            val myHandle = Process.myUserHandle()
            val result = mutableListOf<AppInfo>()

            for (userHandle in userManager.userProfiles) {
                val userSerial = userManager.getSerialNumberForUser(userHandle)
                launcherApps.getActivityList(null, userHandle)
                    .distinctBy { it.componentName.packageName }
                    .filter { it.componentName.packageName != context.packageName }
                    .mapTo(result) { activity ->
                        AppInfo(
                            name = activity.label.toString(),
                            packageName = activity.componentName.packageName,
                            isSystemApp = (activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                            userHandle = userHandle,
                            userSerial = userSerial,
                            isWorkProfile = userHandle != myHandle
                        )
                    }
            }

            val sorted = result.sortedBy { it.name.lowercase() }
            cache = sorted
            sorted
        }
    }

    fun launchApp(packageName: String, userHandle: UserHandle) {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val activities = launcherApps.getActivityList(packageName, userHandle)
        if (activities.isNotEmpty()) {
            launcherApps.startMainActivity(activities[0].componentName, userHandle, null, null)
        }
    }
}

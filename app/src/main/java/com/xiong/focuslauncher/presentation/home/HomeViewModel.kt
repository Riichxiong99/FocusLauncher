package com.xiong.focuslauncher.presentation.home

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xiong.focuslauncher.data.local.AppDatabase
import com.xiong.focuslauncher.data.local.entity.FrictionType
import com.xiong.focuslauncher.data.local.entity.PinnedApp
import com.xiong.focuslauncher.data.repository.AppRepository
import com.xiong.focuslauncher.domain.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val database = AppDatabase.getDatabase(application)
    private val frictionDao = database.appFrictionDao()
    private val pinnedAppDao = database.pinnedAppDao()
    private val pm = application.packageManager

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _blockedAppsInfo = MutableStateFlow<List<AppInfo>>(emptyList())

    private val _attemptCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val attemptCounts: StateFlow<Map<String, Int>> = _attemptCounts.asStateFlow()

    private val _pinnedKeys: StateFlow<Set<Pair<String, Long>>> =
        pinnedAppDao.getAll()
            .map { list -> list.map { it.packageName to it.userSerial }.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _apps, _searchQuery, _blockedAppsInfo, _pinnedKeys
    ) { apps, query, blockedInfos, pinnedKeys ->
        val trimmed = query.trim()
        val blockedPkgs = blockedInfos.map { it.packageName }.toSet()
        val baseApps = if (trimmed.isBlank()) apps else apps.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
            it.packageName.contains(trimmed, ignoreCase = true)
        }
        val filteredBlocked = if (trimmed.isBlank()) blockedInfos else blockedInfos.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
            it.packageName.contains(trimmed, ignoreCase = true)
        }
        val cleanNormal = baseApps.filter { it.packageName !in blockedPkgs }
        (cleanNormal + filteredBlocked)
            .map { app -> app.copy(isPinned = (app.packageName to app.userSerial) in pinnedKeys) }
            .sortedWith(compareBy({ !it.isPinned }, { it.name.lowercase() }))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _showFrictionDialog = MutableStateFlow<Pair<String, FrictionType>?>(null)
    val showFrictionDialog: StateFlow<Pair<String, FrictionType>?> = _showFrictionDialog.asStateFlow()

    private var pendingLaunchApp: AppInfo? = null

    init {
        loadApps()
        viewModelScope.launch {
            database.focusSessionDao().getActiveSession().collect { session ->
                if (session != null && session.isActive && session.strictMode) {
                    val infos = withContext(Dispatchers.IO) {
                        session.blockedApps.mapNotNull { entry ->
                            val parts = entry.split(":")
                            if (parts.size != 2) return@mapNotNull null
                            val pkg = parts[0]
                            val serial = parts[1].toLongOrNull() ?: return@mapNotNull null
                            if (serial != 0L) return@mapNotNull null
                            try {
                                val ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)
                                AppInfo(
                                    name = pm.getApplicationLabel(ai).toString(),
                                    packageName = pkg,
                                    isSystemApp = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                                    userHandle = Process.myUserHandle(),
                                    userSerial = 0L,
                                    isWorkProfile = false,
                                    isBlocked = true
                                )
                            } catch (_: Exception) { null }
                        }
                    }
                    _blockedAppsInfo.value = infos
                } else {
                    _blockedAppsInfo.value = emptyList()
                    _attemptCounts.value = emptyMap()
                }
            }
        }
    }

    private fun loadApps() {
        viewModelScope.launch {
            _isLoading.value = true
            _apps.value = repository.getInstalledApps()
            _isLoading.value = false
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun launchApp(app: AppInfo) {
        if (app.isBlocked) {
            val updated = _attemptCounts.value.toMutableMap()
            updated[app.packageName] = (updated[app.packageName] ?: 0) + 1
            _attemptCounts.value = updated
            return
        }
        viewModelScope.launch {
            val friction = frictionDao.getFriction(app.packageName, app.userSerial)
            if (friction != null && friction.frictionType != FrictionType.NONE) {
                pendingLaunchApp = app
                _showFrictionDialog.value = app.name to friction.frictionType
            } else {
                repository.launchApp(app.packageName, app.userHandle)
            }
        }
    }

    fun dismissFrictionDialog() {
        _showFrictionDialog.value = null
        pendingLaunchApp = null
    }

    fun confirmFrictionAndLaunch() {
        pendingLaunchApp?.let { app ->
            repository.launchApp(app.packageName, app.userHandle)
            dismissFrictionDialog()
        }
    }

    fun togglePin(app: AppInfo) {
        viewModelScope.launch {
            val key = PinnedApp(app.packageName, app.userSerial)
            if (app.isPinned) pinnedAppDao.delete(key) else pinnedAppDao.insert(key)
        }
    }
}

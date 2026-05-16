package com.xiong.focuslauncher.presentation.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xiong.focuslauncher.data.local.AppDatabase
import com.xiong.focuslauncher.data.local.entity.AppFriction
import com.xiong.focuslauncher.data.local.entity.FrictionType
import android.content.Context
import android.content.SharedPreferences
import com.xiong.focuslauncher.data.repository.AppRepository
import com.xiong.focuslauncher.domain.model.AppInfo
import com.xiong.focuslauncher.util.RootUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val appRepository = AppRepository(application)
    private val frictionDao = database.appFrictionDao()

    private val prefs: SharedPreferences =
        application.getSharedPreferences("focus_launcher_prefs", Context.MODE_PRIVATE)

    private val _isRootAvailable = MutableStateFlow(false)
    val isRootAvailable: StateFlow<Boolean> = _isRootAvailable.asStateFlow()

    private val _strictModeEnabled = MutableStateFlow(prefs.getBoolean("strict_mode_enabled", false))
    val strictModeEnabled: StateFlow<Boolean> = _strictModeEnabled.asStateFlow()

    fun setStrictMode(enabled: Boolean) {
        prefs.edit().putBoolean("strict_mode_enabled", enabled).apply()
        _strictModeEnabled.value = enabled
    }

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    // Key: (packageName, userSerial)
    private val _frictionSettings = MutableStateFlow<Map<Pair<String, Long>, FrictionType>>(emptyMap())
    val frictionSettings: StateFlow<Map<Pair<String, Long>, FrictionType>> = _frictionSettings.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filteredApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val filteredApps: StateFlow<List<AppInfo>> = _filteredApps.asStateFlow()

    init {
        loadApps()
        loadFrictionSettings()
        viewModelScope.launch(Dispatchers.IO) {
            _isRootAvailable.value = RootUtils.isRootAvailable()
        }
    }

    private fun loadApps() {
        viewModelScope.launch {
            val loadedApps = appRepository.getInstalledApps()
            _apps.value = loadedApps
            _filteredApps.value = loadedApps
        }
    }

    private fun loadFrictionSettings() {
        viewModelScope.launch {
            frictionDao.getAllFriction().collect { frictionList ->
                _frictionSettings.value = frictionList.associate {
                    (it.packageName to it.userSerial) to it.frictionType
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        val trimmed = query.trim()
        _filteredApps.value = if (trimmed.isBlank()) {
            _apps.value
        } else {
            _apps.value.filter {
                it.name.contains(trimmed, ignoreCase = true)
            }
        }
    }

    fun updateFriction(packageName: String, appName: String, userSerial: Long, type: FrictionType) {
        viewModelScope.launch {
            val friction = AppFriction(
                packageName = packageName,
                userSerial = userSerial,
                appName = appName,
                frictionType = type
            )
            frictionDao.insert(friction)
        }
    }

    fun getFrictionType(packageName: String, userSerial: Long): FrictionType {
        return _frictionSettings.value[packageName to userSerial] ?: FrictionType.NONE
    }
}

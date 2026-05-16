package com.xiong.focuslauncher.domain.model

import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable

@Immutable
data class AppInfo(
    val name: String,
    val packageName: String,
    val isSystemApp: Boolean = false,
    val userHandle: UserHandle = Process.myUserHandle(),
    val userSerial: Long = 0L,
    val isWorkProfile: Boolean = false,
    val isBlocked: Boolean = false,
    val isPinned: Boolean = false
)

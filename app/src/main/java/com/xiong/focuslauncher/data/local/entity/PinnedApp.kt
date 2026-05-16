package com.xiong.focuslauncher.data.local.entity

import androidx.room.Entity

@Entity(tableName = "pinned_apps", primaryKeys = ["packageName", "userSerial"])
data class PinnedApp(
    val packageName: String,
    val userSerial: Long = 0L
)

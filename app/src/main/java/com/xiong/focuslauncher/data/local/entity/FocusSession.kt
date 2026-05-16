package com.xiong.focuslauncher.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "focus_sessions")
@TypeConverters(Converters::class)
data class FocusSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val durationMinutes: Int,
    val blockedApps: List<String>,
    val isActive: Boolean,
    val completedSuccessfully: Boolean = false,
    val strictMode: Boolean = false
)

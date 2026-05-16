package com.xiong.focuslauncher.data.local.entity

import androidx.room.Entity

@Entity(tableName = "app_friction", primaryKeys = ["packageName", "userSerial"])
data class AppFriction(
    val packageName: String,
    val userSerial: Long = 0L,
    val appName: String,
    val frictionType: FrictionType = FrictionType.NONE
)

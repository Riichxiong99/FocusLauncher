package com.xiong.focuslauncher.data.local.entity

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return Gson().toJson(value)
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        val listType = object : TypeToken<List<String>>() {}.type
        return Gson().fromJson(value, listType)
    }

    @TypeConverter
    fun fromFrictionType(value: FrictionType): String {
        return value.name
    }

    @TypeConverter
    fun toFrictionType(value: String): FrictionType {
        return try {
            FrictionType.valueOf(value)
        } catch (e: IllegalArgumentException) {
            FrictionType.NONE
        }
    }
}

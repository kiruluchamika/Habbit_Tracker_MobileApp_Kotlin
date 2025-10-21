package com.example.habbittrackerapp.database

import androidx.room.TypeConverter
import com.example.habbittrackerapp.data.Period
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Room type converters for complex types.
 */
class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromStringList(value: List<String>?): String? =
        value?.let { gson.toJson(it) }

    @TypeConverter
    fun toStringList(value: String?): List<String>? =
        value?.let {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson<List<String>>(it, type)
        }

    @TypeConverter
    fun fromPeriod(p: Period?): String? = p?.name

    @TypeConverter
    fun toPeriod(name: String?): Period? = name?.let { runCatching { Period.valueOf(it) }.getOrNull() }
}

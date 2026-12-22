package com.pulseroutines.app.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromStringSet(value: Set<String>): String = value.joinToString(",")

    @TypeConverter
    fun toStringSet(value: String): Set<String> =
        if (value.isBlank()) emptySet()
        else value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

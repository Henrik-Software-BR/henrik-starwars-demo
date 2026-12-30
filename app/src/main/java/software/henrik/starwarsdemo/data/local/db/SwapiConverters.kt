package software.henrik.starwarsdemo.data.local.db

import androidx.room.TypeConverter
import software.henrik.starwarsdemo.domain.model.ResourceType

class SwapiConverters {
    @TypeConverter
    fun fromResourceType(value: ResourceType): String = value.path

    @TypeConverter
    fun toResourceType(value: String): ResourceType =
        ResourceType.entries.first { it.path == value }

    @TypeConverter
    fun fromIntList(value: List<Int>): String = value.joinToString(",")

    @TypeConverter
    fun toIntList(value: String): List<Int> =
        if (value.isEmpty()) emptyList() else value.split(',').map(String::toInt)
}
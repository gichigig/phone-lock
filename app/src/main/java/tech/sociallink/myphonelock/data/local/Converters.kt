package tech.sociallink.myphonelock.data.local

import androidx.room.TypeConverter
import tech.sociallink.myphonelock.data.model.SessionStatus

class Converters {
    @TypeConverter
    fun fromPackageList(packages: List<String>?): String {
        return packages?.joinToString(",") ?: ""
    }

    @TypeConverter
    fun toPackageList(data: String?): List<String> {
        if (data.isNullOrEmpty()) return emptyList()
        return data.split(",").filter { it.isNotBlank() }
    }

    @TypeConverter
    fun fromSessionStatus(status: SessionStatus?): String {
        return status?.name ?: SessionStatus.IDLE.name
    }

    @TypeConverter
    fun toSessionStatus(value: String?): SessionStatus {
        return try {
            if (value.isNullOrEmpty()) SessionStatus.IDLE else SessionStatus.valueOf(value)
        } catch (e: IllegalArgumentException) {
            SessionStatus.IDLE
        }
    }
}


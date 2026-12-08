package com.paab.app.data.local

import androidx.room.TypeConverter
import com.paab.app.data.local.entity.ShareImportStatus

class ShareImportStatusConverter {
    @TypeConverter
    fun fromStatus(status: ShareImportStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): ShareImportStatus = ShareImportStatus.valueOf(value)
}

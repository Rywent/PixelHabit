package com.rywent.pixelhabit.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object Migration3To4 : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.addColumnIfMissing("habits", "scheduleHistory", "TEXT")
        db.addColumnIfMissing("lifestyles", "isPinned", "INTEGER NOT NULL DEFAULT 0")
    }
}

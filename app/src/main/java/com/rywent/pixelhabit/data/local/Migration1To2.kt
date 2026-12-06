package com.rywent.pixelhabit.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object Migration1To2 : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.addColumnIfMissing("users", "currentStreak", "INTEGER NOT NULL DEFAULT 0")
        db.addColumnIfMissing("users", "bestStreak", "INTEGER NOT NULL DEFAULT 0")
        db.addColumnIfMissing("users", "updatedAt", "INTEGER NOT NULL DEFAULT 0")
        db.addColumnIfMissing("users", "habitRemindersEnabled", "INTEGER NOT NULL DEFAULT 1")
        db.addColumnIfMissing("users", "streakNotificationsEnabled", "INTEGER NOT NULL DEFAULT 1")
        db.addColumnIfMissing("users", "motivationEnabled", "INTEGER NOT NULL DEFAULT 1")
        db.addColumnIfMissing("habits", "description", "TEXT NOT NULL DEFAULT ''")
        db.addColumnIfMissing("habits", "specificTime", "TEXT")
        db.addColumnIfMissing("habits", "customDays", "TEXT")
        db.addColumnIfMissing("habits", "lifestyleId", "TEXT REFERENCES lifestyles(id) ON DELETE SET NULL")
        db.addColumnIfMissing("habit_completions", "isPostponed", "INTEGER NOT NULL DEFAULT 0")
        db.addColumnIfMissing("habit_completions", "postponeReason", "TEXT")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS quests (
                id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL,
                iconPath TEXT NOT NULL, iconColorArgb INTEGER NOT NULL, totalDays INTEGER NOT NULL,
                currentDay INTEGER NOT NULL, daysLeft INTEGER NOT NULL, startDate TEXT NOT NULL,
                endDate TEXT NOT NULL, isCompleted INTEGER NOT NULL, completionPercent REAL NOT NULL,
                failureMode TEXT NOT NULL, isFailed INTEGER NOT NULL, lastCompletionDate TEXT,
                skippedDays INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                userId TEXT NOT NULL, FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.addColumnIfMissing("quests", "failureMode", "TEXT NOT NULL DEFAULT 'SHIFT'")
        db.addColumnIfMissing("quests", "isFailed", "INTEGER NOT NULL DEFAULT 0")
        db.addColumnIfMissing("quests", "lastCompletionDate", "TEXT")
        db.addColumnIfMissing("quests", "skippedDays", "INTEGER NOT NULL DEFAULT 0")

        db.execSQL(
            """
            DELETE FROM habit_completions
            WHERE rowid NOT IN (
                SELECT MAX(rowid) FROM habit_completions GROUP BY habitId, date
            )
            """.trimIndent()
        )
        db.execSQL("DROP INDEX IF EXISTS index_habit_completions_habitId_date")
        db.execSQL(
            "CREATE UNIQUE INDEX index_habit_completions_habitId_date ON habit_completions (habitId, date)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS focus_sessions (
                id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, habitId TEXT, habitName TEXT,
                phase TEXT NOT NULL, plannedSeconds INTEGER NOT NULL, actualSeconds INTEGER NOT NULL,
                completed INTEGER NOT NULL, startedAt INTEGER NOT NULL, finishedAt INTEGER NOT NULL,
                date TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS focus_presets (
                id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, name TEXT NOT NULL,
                focusMin INTEGER NOT NULL, shortBreakMin INTEGER NOT NULL, longBreakMin INTEGER NOT NULL,
                longBreakEvery INTEGER NOT NULL, stagesJson TEXT, isDefault INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

}

internal fun SupportSQLiteDatabase.addColumnIfMissing(
    table: String,
    column: String,
    definition: String
) {
    val exists = query("PRAGMA table_info(`$table`)").use { cursor ->
        val nameIndex = cursor.getColumnIndexOrThrow("name")
        var found = false
        while (cursor.moveToNext() && !found) {
            found = cursor.getString(nameIndex) == column
        }
        found
    }
    if (!exists) execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
}

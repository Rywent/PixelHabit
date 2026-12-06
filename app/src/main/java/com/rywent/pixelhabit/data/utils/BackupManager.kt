package com.rywent.pixelhabit.data.utils

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import androidx.room.withTransaction
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.entity.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {

    internal data class BackupSnapshot(
        val version: Int,
        val exportDate: Long,
        val users: List<UserEntity>,
        val lifestyles: List<LifestyleEntity>,
        val habits: List<HabitEntity>,
        val completions: List<HabitCompletionEntity>,
        val quests: List<QuestEntity>,
        val focusSessions: List<FocusSessionEntity>,
        val focusPresets: List<FocusPresetEntity>
    )

    data class BackupResult(
        val success: Boolean,
        val message: String,
        val fileName: String? = null,
        val filePath: String? = null
    )

    suspend fun exportAllData(): BackupResult = withContext(Dispatchers.IO) {
        try {
            val backupJson = database.withTransaction { createBackupJson() }

            val fileName = "pixelhabit_backup_${getCurrentTimestamp()}.json"
            val file = saveToDownloads(backupJson.toString(2), fileName)

            BackupResult(
                success = true,
                message = "Backup successfully saved.",
                fileName = fileName,
                filePath = file.absolutePath
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackupResult(false, "Export error: ${e.localizedMessage}")
        }
    }

    internal suspend fun createBackupJson(): JSONObject = JSONObject().apply {
        put("version", 5)
        put("exportDate", System.currentTimeMillis())
        put("appVersion", getAppVersion())

        val users = database.userDao().getAllUsers().first()

        put("users", createJsonArray(users) { user ->
            JSONObject().apply {
                put("id", user.id)
                put("name", user.name)
                put("currentStreak", user.currentStreak)
                put("bestStreak", user.bestStreak)
                put("habitRemindersEnabled", user.habitRemindersEnabled)
                put("streakNotificationsEnabled", user.streakNotificationsEnabled)
                put("motivationEnabled", user.motivationEnabled)
                put("createdAt", user.createdAt)
                put("lastActiveAt", user.lastActiveAt)
                put("updatedAt", user.updatedAt)
            }
        })

        put("lifestyles", createJsonArray(
            users.flatMap { database.lifestyleDao().getLifestylesByUserId(it.id).first() }
        ) { ls ->
            JSONObject().apply {
                put("id", ls.id)
                put("name", ls.name)
                put("description", ls.description)
                put("iconPath", ls.iconPath)
                put("iconColorArgb", ls.iconColorArgb)
                put("category", ls.category)
                put("createdDate", ls.createdDate)
                put("isActive", ls.isActive)
                put("isPinned", ls.isPinned)
                put("userId", ls.userId)
            }
        })

        put("habits", createJsonArray(
            users.flatMap { database.habitDao().getAllHabits(it.id).first() }
        ) { habit ->
            JSONObject().apply {
                put("id", habit.id)
                put("name", habit.name)
                put("description", habit.description)
                put("iconPath", habit.iconPath)
                put("timeOfDayIconPath", habit.timeOfDayIconPath)
                put("lifestyleIconPath", habit.lifestyleIconPath)
                put("colorArgb", habit.colorArgb)
                put("lifestyleColorArgb", habit.lifestyleColorArgb)
                put("frequency", habit.frequency)
                put("timeOfDay", habit.timeOfDay)
                put("specificTime", habit.specificTime)
                put("lifestyleName", habit.lifestyleName)
                put("customDays", habit.customDays)
                put("scheduleHistory", habit.scheduleHistory)
                put("weeklyProgress", habit.weeklyProgress)
                put("weeklyDone", habit.weeklyDone)
                put("weeklyGoal", habit.weeklyGoal)
                put("currentStreak", habit.currentStreak)
                put("bestStreak", habit.bestStreak)
                put("createdAt", habit.createdAt)
                put("updatedAt", habit.updatedAt)
                put("userId", habit.userId)
                put("lifestyleId", habit.lifestyleId)
            }
        })

        put("habitCompletions", createJsonArray(
            database.habitCompletionDao().getAllCompletions()
        ) { comp ->
            JSONObject().apply {
                put("id", comp.id)
                put("habitId", comp.habitId)
                put("date", comp.date)
                put("completed", comp.completed)
                put("completedAt", comp.completedAt)
                put("isPostponed", comp.isPostponed)
                put("postponeReason", comp.postponeReason)
            }
        })

        put("quests", createJsonArray(
            users.flatMap { database.questDao().getAllQuests(it.id).first() }
        ) { quest ->
            JSONObject().apply {
                put("id", quest.id)
                put("name", quest.name)
                put("description", quest.description)
                put("iconPath", quest.iconPath)
                put("iconColorArgb", quest.iconColorArgb)
                put("totalDays", quest.totalDays)
                put("currentDay", quest.currentDay)
                put("daysLeft", quest.daysLeft)
                put("startDate", quest.startDate)
                put("endDate", quest.endDate)
                put("isCompleted", quest.isCompleted)
                put("completionPercent", quest.completionPercent)
                put("failureMode", quest.failureMode)
                put("isFailed", quest.isFailed)
                put("lastCompletionDate", quest.lastCompletionDate)
                put("skippedDays", quest.skippedDays)
                put("checkInDates", quest.checkInDates)
                put("createdAt", quest.createdAt)
                put("updatedAt", quest.updatedAt)
                put("userId", quest.userId)
            }
        })

        put("focusSessions", createJsonArray(
            users.flatMap { database.focusSessionDao().getAll(it.id).first() }
        ) { session ->
            JSONObject().apply {
                put("id", session.id)
                put("userId", session.userId)
                put("habitId", session.habitId)
                put("habitName", session.habitName)
                put("phase", session.phase)
                put("plannedSeconds", session.plannedSeconds)
                put("actualSeconds", session.actualSeconds)
                put("completed", session.completed)
                put("startedAt", session.startedAt)
                put("finishedAt", session.finishedAt)
                put("date", session.date)
            }
        })

        put("focusPresets", createJsonArray(
            users.flatMap { database.focusPresetDao().getAll(it.id).first() }
        ) { preset ->
            JSONObject().apply {
                put("id", preset.id)
                put("userId", preset.userId)
                put("name", preset.name)
                put("focusMin", preset.focusMin)
                put("shortBreakMin", preset.shortBreakMin)
                put("longBreakMin", preset.longBreakMin)
                put("longBreakEvery", preset.longBreakEvery)
                put("stagesJson", preset.stagesJson)
                put("isDefault", preset.isDefault)
                put("createdAt", preset.createdAt)
            }
        })
    }

    internal fun parseBackup(fileContent: String): BackupSnapshot {
        val json = JSONObject(fileContent)
        val version = json.optInt("version", -1)
        require(version in 2..5) { "Unsupported PixelHabit backup version." }

        val users = json.readArray("users") { obj ->
            UserEntity(
                id = obj.getString("id"),
                name = obj.getString("name"),
                currentStreak = obj.optInt("currentStreak", 0),
                bestStreak = obj.optInt("bestStreak", 0),
                habitRemindersEnabled = obj.optBoolean("habitRemindersEnabled", true),
                streakNotificationsEnabled = obj.optBoolean("streakNotificationsEnabled", true),
                motivationEnabled = obj.optBoolean("motivationEnabled", true),
                createdAt = obj.optLong("createdAt"),
                lastActiveAt = obj.optLong("lastActiveAt"),
                updatedAt = obj.optLong("updatedAt")
            )
        }

        val lifestyles = json.readArray("lifestyles") { obj ->
            LifestyleEntity(
                id = obj.getString("id"),
                name = obj.getString("name"),
                description = obj.getString("description"),
                iconPath = obj.getString("iconPath"),
                iconColorArgb = obj.getLong("iconColorArgb"),
                category = obj.getString("category"),
                createdDate = obj.optLong("createdDate"),
                isActive = obj.optBoolean("isActive", true),
                userId = obj.getString("userId"),
                isPinned = obj.optBoolean("isPinned")
            )
        }

        val habits = json.readArray("habits") { obj ->
            HabitEntity(
                id = obj.getString("id"),
                name = obj.getString("name"),
                description = obj.optString("description", ""),
                iconPath = obj.getString("iconPath"),
                timeOfDayIconPath = obj.getString("timeOfDayIconPath"),
                lifestyleIconPath = obj.nullableString("lifestyleIconPath")?.ifBlank { null },
                colorArgb = obj.getLong("colorArgb"),
                lifestyleColorArgb = obj.getLong("lifestyleColorArgb"),
                frequency = obj.getString("frequency"),
                timeOfDay = obj.getString("timeOfDay"),
                specificTime = obj.nullableString("specificTime")?.ifBlank { null },
                lifestyleName = obj.getString("lifestyleName"),
                customDays = obj.nullableString("customDays")?.ifBlank { null },
                weeklyProgress = obj.optDouble("weeklyProgress", 0.0).toFloat(),
                weeklyDone = obj.optInt("weeklyDone"),
                weeklyGoal = obj.optInt("weeklyGoal"),
                currentStreak = obj.optInt("currentStreak"),
                bestStreak = obj.optInt("bestStreak"),
                createdAt = obj.optLong("createdAt"),
                updatedAt = obj.optLong("updatedAt"),
                userId = obj.getString("userId"),
                lifestyleId = obj.nullableString("lifestyleId")?.ifBlank { null },
                scheduleHistory = obj.nullableString("scheduleHistory")?.ifBlank { null }
            )
        }

        val completions = json.readArray("habitCompletions") { obj ->
            HabitCompletionEntity(
                id = obj.getString("id"),
                habitId = obj.getString("habitId"),
                date = obj.getString("date"),
                completed = obj.getBoolean("completed"),
                completedAt = if (obj.isNull("completedAt")) null else obj.getLong("completedAt"),
                isPostponed = obj.optBoolean("isPostponed", false),
                postponeReason = obj.nullableString("postponeReason")
            )
        }

        val quests = json.readArray("quests") { obj ->
            QuestEntity(
                id = obj.getString("id"),
                name = obj.getString("name"),
                description = obj.optString("description", ""),
                iconPath = obj.getString("iconPath"),
                iconColorArgb = obj.getLong("iconColorArgb"),
                totalDays = obj.getInt("totalDays"),
                currentDay = obj.getInt("currentDay"),
                daysLeft = obj.getInt("daysLeft"),
                startDate = obj.getString("startDate"),
                endDate = obj.getString("endDate"),
                isCompleted = obj.getBoolean("isCompleted"),
                completionPercent = obj.optDouble("completionPercent", 0.0).toFloat(),
                failureMode = obj.optString("failureMode", "SHIFT"),
                isFailed = obj.optBoolean("isFailed", false),
                lastCompletionDate = obj.nullableString("lastCompletionDate"),
                skippedDays = obj.optInt("skippedDays", 0),
                checkInDates = obj.nullableString("checkInDates"),
                createdAt = obj.optLong("createdAt"),
                updatedAt = obj.optLong("updatedAt"),
                userId = obj.getString("userId")
            ).also { quest ->
                require(quest.totalDays > 0 && quest.daysLeft in 0..quest.totalDays) {
                    "Invalid progress for quest ${quest.name}."
                }
                QuestUtils.parseSavedDate(quest.startDate)
                QuestUtils.parseSavedDate(quest.endDate)
                quest.lastCompletionDate?.let(QuestUtils::parseSavedDate)
                QuestUtils.parseCheckInDates(quest.checkInDates)
            }
        }

        val focusSessions = json.readArray("focusSessions", required = version >= 3) { obj ->
            FocusSessionEntity(
                id = obj.getString("id"),
                userId = obj.getString("userId"),
                habitId = obj.nullableString("habitId"),
                habitName = obj.nullableString("habitName"),
                phase = obj.getString("phase"),
                plannedSeconds = obj.getInt("plannedSeconds"),
                actualSeconds = obj.getInt("actualSeconds"),
                completed = obj.getBoolean("completed"),
                startedAt = obj.getLong("startedAt"),
                finishedAt = obj.getLong("finishedAt"),
                date = obj.getString("date")
            )
        }

        val focusPresets = json.readArray("focusPresets", required = version >= 3) { obj ->
            FocusPresetEntity(
                id = obj.getString("id"),
                userId = obj.getString("userId"),
                name = obj.getString("name"),
                focusMin = obj.getInt("focusMin"),
                shortBreakMin = obj.getInt("shortBreakMin"),
                longBreakMin = obj.getInt("longBreakMin"),
                longBreakEvery = obj.optInt("longBreakEvery", 4),
                stagesJson = obj.nullableString("stagesJson"),
                isDefault = obj.optBoolean("isDefault", false),
                createdAt = obj.optLong("createdAt")
            )
        }

        val userIds = users.map { it.id }.toSet()
        val lifestyleIds = lifestyles.map { it.id }.toSet()
        val habitIds = habits.map { it.id }.toSet()
        require("default_user" in userIds) { "The backup is missing the PixelHabit profile." }
        require(lifestyles.all { it.userId in userIds } &&
                habits.all { it.userId in userIds && (it.lifestyleId == null || it.lifestyleId in lifestyleIds) } &&
                completions.all { it.habitId in habitIds } &&
                quests.all { it.userId in userIds } &&
                focusSessions.all { it.userId in userIds } &&
                focusPresets.all { it.userId in userIds }) {
            "The backup contains records with missing references."
        }

        val dailyCompletions = completions.associateBy { it.habitId to it.date }.values.toList()
        return BackupSnapshot(
            version, json.optLong("exportDate"), users, lifestyles, habits, dailyCompletions,
            quests, focusSessions, focusPresets
        )
    }

    internal suspend fun restore(backup: BackupSnapshot): BackupResult = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                database.focusSessionDao().deleteAll()
                database.focusPresetDao().deleteAll()
                database.habitCompletionDao().deleteAll()
                database.questDao().deleteAll()
                database.habitDao().deleteAll()
                database.lifestyleDao().deleteAll()
                database.userDao().deleteAll()

                backup.users.forEach { database.userDao().insertUser(it) }
                backup.lifestyles.forEach { database.lifestyleDao().insertLifestyle(it) }
                backup.habits.forEach { database.habitDao().insertHabit(it) }
                backup.completions.forEach { database.habitCompletionDao().upsertCompletion(it) }
                backup.quests.forEach { database.questDao().insertQuest(it) }
                backup.focusSessions.forEach { database.focusSessionDao().insert(it) }
                backup.focusPresets.forEach { database.focusPresetDao().insert(it) }
            }
            BackupResult(true, "Data successfully imported! Please restart the application.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackupResult(false, "Import error: ${e.localizedMessage}")
        }
    }

    private inline fun <T> JSONObject.readArray(
        key: String,
        required: Boolean = true,
        decode: (JSONObject) -> T
    ): List<T> {
        if (!required && !has(key)) return emptyList()
        val array = getJSONArray(key)
        val ids = mutableSetOf<String>()
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val id = item.getString("id")
            require(id.isNotBlank() && ids.add(id)) { "Invalid or duplicate ID in $key." }
            decode(item)
        }
    }

    private fun JSONObject.nullableString(key: String): String? =
        if (isNull(key)) null else getString(key)

    private inline fun <T> createJsonArray(items: List<T>, transform: (T) -> JSONObject): JSONArray =
        JSONArray().apply { items.forEach { put(transform(it)) } }

    private fun saveToDownloads(content: String, fileName: String): File {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)) {
            "Could not create the backup file."
        }

        try {
            checkNotNull(resolver.openOutputStream(uri)) { "Could not open the backup file." }.use {
                it.write(content.toByteArray(Charsets.UTF_8))
            }
            check(resolver.update(uri, ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }, null, null) == 1) { "Could not publish the backup file." }
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }

        return File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
    }

    private fun getCurrentTimestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHMMSS", Locale.getDefault()).format(Date())

    private fun getAppVersion(): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }
}

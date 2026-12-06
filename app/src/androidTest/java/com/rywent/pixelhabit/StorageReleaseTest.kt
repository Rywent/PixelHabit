package com.rywent.pixelhabit

import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.Migration1To2
import com.rywent.pixelhabit.data.local.Migration2To3
import com.rywent.pixelhabit.data.local.Migration3To4
import com.rywent.pixelhabit.data.local.entity.FocusSessionEntity
import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.local.entity.LifestyleEntity
import com.rywent.pixelhabit.data.local.entity.QuestEntity
import com.rywent.pixelhabit.data.local.entity.UserEntity
import com.rywent.pixelhabit.data.repository.FocusRepository
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.LifestyleRepository
import com.rywent.pixelhabit.data.repository.QuestRepository
import com.rywent.pixelhabit.data.utils.BackupManager
import com.rywent.pixelhabit.data.utils.isScheduledDay
import com.rywent.pixelhabit.presentation.screens.focus.AmbientSoundPlayer
import com.rywent.pixelhabit.presentation.screens.focus.FocusViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class StorageReleaseTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun migrationPreservesFocusDataFromVersionOne() = runBlocking {
        val name = "focus-v1-${UUID.randomUUID()}"
        try {
            Room.databaseBuilder(context, AppDatabase::class.java, name).build().useDatabase { database ->
                database.userDao().insertUser(profile)
                database.focusSessionDao().insert(session)
                database.openHelper.writableDatabase.version = 1
            }
            Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(Migration1To2, Migration2To3, Migration3To4)
                .build().useDatabase { database ->
                    assertEquals(4, database.openHelper.writableDatabase.version)
                    assertEquals(session, database.focusSessionDao().getAll(profile.id).first().single())
                }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migrationPreservesPreFocusDataAndReconcilesDuplicateMarks() = runBlocking {
        val name = "pre-focus-v1-${UUID.randomUUID()}"
        try {
            Room.databaseBuilder(context, AppDatabase::class.java, name).build().useDatabase { database ->
                database.userDao().insertUser(profile)
                database.habitDao().insertHabit(habit)
                val sqlite = database.openHelper.writableDatabase
                sqlite.execSQL("DROP TABLE focus_sessions")
                sqlite.execSQL("DROP TABLE focus_presets")
                sqlite.execSQL("DROP TABLE habit_completions")
                sqlite.execSQL(
                    """
                    CREATE TABLE habit_completions (
                        id TEXT NOT NULL PRIMARY KEY, habitId TEXT NOT NULL, date TEXT NOT NULL,
                        completed INTEGER NOT NULL, completedAt INTEGER,
                        FOREIGN KEY(habitId) REFERENCES habits(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    "CREATE INDEX index_habit_completions_habitId_date ON habit_completions (habitId, date)"
                )
                sqlite.execSQL(
                    """
                    INSERT INTO habit_completions VALUES
                    ('first', 'habit', '2026-12-01', 1, 100), ('latest', 'habit', '2026-12-01', 0, NULL)
                    """.trimIndent()
                )
                sqlite.execSQL("DROP TABLE quests")
                sqlite.execSQL(
                    """
                    CREATE TABLE quests (
                        id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL,
                        iconPath TEXT NOT NULL, iconColorArgb INTEGER NOT NULL, totalDays INTEGER NOT NULL,
                        currentDay INTEGER NOT NULL, daysLeft INTEGER NOT NULL, startDate TEXT NOT NULL,
                        endDate TEXT NOT NULL, isCompleted INTEGER NOT NULL, completionPercent REAL NOT NULL,
                        createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, userId TEXT NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    INSERT INTO quests VALUES
                    ('quest', 'Daily reading', '', 'Book', 0, 3, 1, 3,
                    '01.12.2026', '03.12.2026', 0, 0.0, 1, 1, 'default_user')
                    """.trimIndent()
                )
                sqlite.version = 1
            }
            Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(Migration1To2, Migration2To3, Migration3To4)
                .build().useDatabase { database ->
                    assertEquals(4, database.openHelper.writableDatabase.version)
                    assertEquals(habit, database.habitDao().getHabitById(habit.id))
                    val retainedMark = database.habitCompletionDao().getAllCompletions().single()
                    assertEquals("latest", retainedMark.id)
                    assertFalse(retainedMark.completed)
                    assertEquals("SHIFT", database.questDao().getQuestById("quest")?.failureMode)
                    assertNull(database.questDao().getQuestById("quest")?.checkInDates)
                }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migrationPreservesHabitsFromTheFirstRoomSchema() = runBlocking {
        val name = "first-v1-${UUID.randomUUID()}"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
                sqlite.execSQL(
                    """
                    CREATE TABLE users (
                        id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL, lastActiveAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE lifestyles (
                        id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL,
                        iconPath TEXT NOT NULL, iconColorArgb INTEGER NOT NULL, category TEXT NOT NULL,
                        createdDate INTEGER NOT NULL, isActive INTEGER NOT NULL, userId TEXT NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE habits (
                        id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, iconPath TEXT NOT NULL,
                        timeOfDayIconPath TEXT NOT NULL, lifestyleIconPath TEXT, colorArgb INTEGER NOT NULL,
                        lifestyleColorArgb INTEGER NOT NULL, frequency TEXT NOT NULL, timeOfDay TEXT NOT NULL,
                        lifestyleName TEXT NOT NULL, weeklyProgress REAL NOT NULL, weeklyDone INTEGER NOT NULL,
                        weeklyGoal INTEGER NOT NULL, currentStreak INTEGER NOT NULL, bestStreak INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, userId TEXT NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE habit_completions (
                        id TEXT NOT NULL PRIMARY KEY, habitId TEXT NOT NULL, date TEXT NOT NULL,
                        completed INTEGER NOT NULL, completedAt INTEGER,
                        FOREIGN KEY(habitId) REFERENCES habits(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                sqlite.execSQL("INSERT INTO users VALUES ('default_user', 'Test', 1, 1)")
                sqlite.execSQL(
                    """
                    INSERT INTO habits VALUES (
                        'habit', 'Read', 'Book', 'Sun', NULL, 0, 0, 'Weekdays', 'Morning',
                        'Other', 0.2, 1, 5, 1, 1, 1, 1, 'default_user'
                    )
                    """.trimIndent()
                )
                sqlite.execSQL("INSERT INTO habit_completions VALUES ('mark', 'habit', '2026-12-01', 1, 1)")
                sqlite.version = 1
            }
            Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(Migration1To2, Migration2To3, Migration3To4)
                .build().useDatabase { database ->
                    val retained = checkNotNull(database.habitDao().getHabitById("habit"))
                    assertEquals("Read", retained.name)
                    assertEquals(1, retained.weeklyDone)
                    assertTrue(isScheduledDay(retained, LocalDate.of(2026, 12, 1)))
                    assertFalse(isScheduledDay(retained, LocalDate.of(2026, 12, 5)))
                    assertNull(retained.scheduleHistory)
                    assertTrue(database.habitCompletionDao().getAllCompletions().single().completed)
                    assertTrue(database.questDao().getAllQuestsOnce(profile.id).isEmpty())
                }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun backupRestoresPostponementQuestRulesFocusAndSettings() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { source ->
            source.userDao().insertUser(profile)
            val lifestyle = LifestyleEntity(
                id = "reading", name = "Reading", description = "", iconPath = "book", iconColorArgb = 0,
                category = "Learning", isActive = true, userId = profile.id, isPinned = true
            )
            source.lifestyleDao().insertLifestyle(lifestyle)
            source.habitDao().insertHabit(habit.copy(scheduleHistory = "2026-12-01=Mon,Tue"))
            source.habitCompletionDao().upsertCompletion(postponed)
            source.questDao().insertQuest(quest)
            source.focusSessionDao().insert(session)
            val sourceManager = BackupManager(context, source)
            val json = source.withTransaction { sourceManager.createBackupJson().toString() }

            Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { destination ->
                val manager = BackupManager(context, destination)
                assertTrue(manager.restore(manager.parseBackup(json)).success)
                assertEquals(profile, destination.userDao().getUserById(profile.id))
                assertEquals(lifestyle, destination.lifestyleDao().getLifestyleById(lifestyle.id))
                assertEquals(postponed, destination.habitCompletionDao().getAllCompletions().single())
                assertEquals(quest, destination.questDao().getQuestById(quest.id))
                assertEquals(session, destination.focusSessionDao().getAll(profile.id).first().single())

                assertTrue(runCatching { manager.parseBackup("{}") }.isFailure)
                assertTrue(runCatching {
                    manager.parseBackup("""{"version":4,"users":[{"id":"default_user","name":"Test"}]}""")
                }.isFailure)
                assertEquals("2026-12-01=Mon,Tue", destination.habitDao().getHabitById(habit.id)?.scheduleHistory)
            }
        }
    }

    @Test
    fun olderBackupsRestoreAndKeepTheLastStoredMarkForEachDay() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            database.userDao().insertUser(profile)
            database.habitDao().insertHabit(habit)
            val manager = BackupManager(context, database)
            val json = manager.createBackupJson()
            json.getJSONArray("users").getJSONObject(0).remove("habitRemindersEnabled")
            json.getJSONArray("habitCompletions")
                .put(JSONObject("""{"id":"first","habitId":"habit","date":"2026-12-01","completed":true}"""))
                .put(JSONObject("""{"id":"latest","habitId":"habit","date":"2026-12-01","completed":false}"""))

            json.put("version", 3)
            assertTrue(manager.restore(manager.parseBackup(json.toString())).success)
            assertTrue(checkNotNull(database.userDao().getUserById(profile.id)).habitRemindersEnabled)

            json.put("version", 2)
            json.remove("focusSessions")
            json.remove("focusPresets")
            assertTrue(manager.restore(manager.parseBackup(json.toString())).success)
            val mark = database.habitCompletionDao().getAllCompletions().single()
            assertEquals("latest", mark.id)
            assertFalse(mark.completed)
        }
    }

    @Test
    fun restoreRollsBackWhenAnInsertFails() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            database.userDao().insertUser(profile)
            database.habitDao().insertHabit(habit)
            database.habitCompletionDao().upsertCompletion(postponed)
            val manager = BackupManager(context, database)
            val original = manager.parseBackup(manager.createBackupJson().toString())
            val invalid = original.copy(
                users = listOf(profile.copy(name = "Changed")),
                completions = listOf(postponed.copy(habitId = "missing-habit"))
            )

            assertFalse(manager.restore(invalid).success)
            assertEquals(profile, database.userDao().getUserById(profile.id))
            assertEquals(habit, database.habitDao().getHabitById(habit.id))
            assertEquals(postponed, database.habitCompletionDao().getAllCompletions().single())
        }
    }

    @Test
    fun concurrentQuestCheckInsCountOnlyOnce() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            database.userDao().insertUser(profile)
            val today = LocalDate.now()
            val repository = QuestRepository(database)
            repository.insertQuest(quest.copy(
                startDate = today.toString(),
                endDate = today.plusDays(2).toString(),
                currentDay = 1,
                daysLeft = 3,
                completionPercent = 0f,
                isFailed = false,
                lastCompletionDate = null,
                checkInDates = null,
                skippedDays = 0
            ))

            List(8) { async(Dispatchers.Default) { repository.incrementQuestProgress(quest.id) } }.awaitAll()

            val updated = checkNotNull(repository.getQuestById(quest.id))
            assertEquals(2, updated.daysLeft)
            assertEquals(1f / 3, updated.completionPercent, 0f)
            assertFalse(updated.isCompleted)
            assertNotNull(updated.lastCompletionDate)
            assertEquals(today.toString(), updated.checkInDates)
        }
    }

    @Test
    fun habitCompletionAndUndoAreIdempotent() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            database.userDao().insertUser(profile)
            val repository = HabitRepository(database)
            repository.insertHabit(habit)
            val today = LocalDate.now().toString()

            repository.toggleCompletion(habit.id, today, true)
            val first = repository.getCompletion(habit.id, today)
            List(8) { async(Dispatchers.Default) { repository.toggleCompletion(habit.id, today, true) } }
                .awaitAll()
            assertEquals(1, database.habitDao().getHabitById(habit.id)?.weeklyDone)
            assertEquals(first, repository.getCompletion(habit.id, today))
            assertEquals(1, repository.observeDailyCompletionCounts(profile.id).first().single().count)

            repository.toggleCompletion(habit.id, today, false)
            repository.toggleCompletion(habit.id, today, false)
            assertEquals(0, database.habitDao().getHabitById(habit.id)?.weeklyDone)
            assertTrue(repository.observeDailyCompletionCounts(profile.id).first().isEmpty())
        }
    }

    @Test
    fun postponedHabitCanBeCompletedAndAStalePostponeDoesNotUndoIt() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            database.userDao().insertUser(profile)
            val repository = HabitRepository(database)
            repository.insertHabit(habit)
            val today = LocalDate.now().toString()

            repository.postponeHabit(habit.id, today, "Travel")
            assertEquals("Travel", repository.getCompletion(habit.id, today)?.postponeReason)
            repository.toggleCompletion(habit.id, today, true)
            repository.postponeHabit(habit.id, today, "Stale request")

            val mark = checkNotNull(repository.getCompletion(habit.id, today))
            assertTrue(mark.completed)
            assertFalse(mark.isPostponed)
            assertNull(mark.postponeReason)
            assertEquals(1, database.habitDao().getHabitById(habit.id)?.weeklyDone)
        }
    }

    @Test
    fun movingAndRenamingALifestyleKeepsHabitHistory() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            database.userDao().insertUser(profile)
            val storedHabit = habit.copy(currentStreak = 40, bestStreak = 42, scheduleHistory = "2026-12-01=Mon,Tue")
            database.habitDao().insertHabit(storedHabit)
            database.habitCompletionDao().upsertCompletion(postponed)
            val lifestyle = LifestyleEntity(
                id = "reading", name = "Reading", description = "", iconPath = "book", iconColorArgb = 0,
                category = "Learning", isActive = true, userId = profile.id
            )
            val repository = LifestyleRepository(database)
            repository.insertLifestyle(lifestyle)
            repository.moveHabits(profile.id, lifestyle.id, listOf(habit.id))
            repository.setPinned(profile.id, lifestyle.id, true)
            repository.updateLifestyle(lifestyle.copy(name = "Books", createdDate = 1))

            val assigned = checkNotNull(database.habitDao().getHabitById(habit.id))
            assertEquals(
                storedHabit.copy(lifestyleId = lifestyle.id, lifestyleName = "Books", lifestyleIconPath = "book", lifestyleColorArgb = 0),
                assigned
            )
            val updated = checkNotNull(database.lifestyleDao().getLifestyleById(lifestyle.id))
            assertEquals(lifestyle.copy(name = "Books", isPinned = true), updated)
            assertEquals(postponed, database.habitCompletionDao().getAllCompletions().single())

            val fallback = lifestyle.copy(id = "default_other", name = "Other")
            repository.deleteLifestyle(lifestyle.id, fallback)
            assertEquals(fallback.id, database.habitDao().getHabitById(habit.id)?.lifestyleId)
            assertEquals(postponed, database.habitCompletionDao().getAllCompletions().single())
        }
    }

    @Test
    fun focusTotalsIncludeOnlyCompletedFocusForTheSelectedUser() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            val dao = database.focusSessionDao()
            dao.insert(session.copy(actualSeconds = 1499))
            dao.insert(session.copy(id = "skipped", completed = false))
            dao.insert(session.copy(id = "break", phase = "SHORT_BREAK"))
            dao.insert(session.copy(id = "other", userId = "another-user"))

            val day = dao.observeDailyFocusTime(profile.id).first().singleOrNull()
            assertNotNull(day)
            assertEquals(session.date, day?.date)
            assertEquals(1500L, day?.seconds)
            assertNull(dao.observeDailyFocusTime("missing").first().singleOrNull())
        }
    }

    @Test
    fun recoveredFocusTimerCanPauseAndSavesTheFullDurationOnCompletion() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().useDatabase { database ->
            val prefsName = "focus-test-${UUID.randomUUID()}"
            val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val isolatedContext = object : ContextWrapper(context) {
                override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
                override fun startForegroundService(service: Intent?): ComponentName? = null
                override fun startService(service: Intent?): ComponentName? = null
                override fun stopService(service: Intent?): Boolean = true
            }
            prefs.edit()
                .putBoolean("has_active_session", true)
                .putBoolean("is_paused", true)
                .putInt("remaining_seconds", 2)
                .putInt("total_seconds", 60)
                .putString("phase", "FOCUS")
                .apply()

            val focus = withContext(Dispatchers.Main) {
                FocusViewModel(
                    isolatedContext,
                    FocusRepository(database.focusSessionDao(), database.focusPresetDao()),
                    HabitRepository(database),
                    AmbientSoundPlayer(isolatedContext)
                )
            }
            try {
                withContext(Dispatchers.Main) {
                    if (!focus.uiState.value.isSilentMode) focus.toggleSilentMode()
                    assertTrue(focus.uiState.value.showInterruptedDialog)
                    focus.continueInterruptedSession()
                    focus.startOrResume()
                    focus.pause()
                }
                delay(1100)
                assertTrue(focus.uiState.value.isPaused)
                assertEquals(2, focus.uiState.value.remainingSeconds)
                withContext(Dispatchers.Main) { focus.startOrResume() }

                val saved = withTimeout(7000) {
                    database.focusSessionDao().getAll(profile.id).first { it.isNotEmpty() }.single()
                }
                assertTrue(saved.completed)
                assertEquals(60, saved.actualSeconds)
                withTimeout(7000) { focus.uiState.first { !it.isRunning } }
                assertFalse(prefs.getBoolean("has_active_session", true))
            } finally {
                withContext(Dispatchers.Main) { focus.viewModelScope.cancel() }
                context.deleteSharedPreferences(prefsName)
            }
        }
    }

    private inline fun <T> AppDatabase.useDatabase(block: (AppDatabase) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }

    private val profile = UserEntity(
        id = "default_user",
        name = "Test",
        habitRemindersEnabled = false,
        motivationEnabled = false
    )
    private val habit = HabitEntity(
        id = "habit", name = "Read", iconPath = "Book", timeOfDayIconPath = "Sun",
        lifestyleIconPath = null, colorArgb = 0, lifestyleColorArgb = 0, frequency = "Every day",
        timeOfDay = "Morning", lifestyleName = "Other", weeklyProgress = 0f, weeklyDone = 0,
        weeklyGoal = 7, currentStreak = 0, bestStreak = 0, userId = profile.id
    )
    private val postponed = HabitCompletionEntity(
        id = "mark", habitId = habit.id, date = "2026-12-01", isPostponed = true, postponeReason = "Travel"
    )
    private val quest = QuestEntity(
        id = "quest", name = "Daily reading", iconPath = "Book", iconColorArgb = 0,
        totalDays = 3, currentDay = 2, daysLeft = 2, startDate = "01.12.2026", endDate = "03.12.2026",
        isCompleted = false, completionPercent = 1f / 3, failureMode = "FAIL", isFailed = true,
        lastCompletionDate = "01.12.2026", skippedDays = 1,
        checkInDates = "2026-12-01", userId = profile.id
    )
    private val session = FocusSessionEntity(
        id = "session", userId = profile.id, habitId = habit.id, habitName = habit.name,
        phase = "FOCUS", plannedSeconds = 1500, actualSeconds = 1500, completed = true,
        startedAt = 1000, finishedAt = 1_501_000, date = "2026-12-01"
    )
}

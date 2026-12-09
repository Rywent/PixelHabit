package com.rywent.pixelhabit.presentation.screens.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.data.utils.BackupManager
import com.rywent.pixelhabit.notifications.habit.HabitNotificationScheduler
import com.rywent.pixelhabit.notifications.motivation.MotivationNotificationScheduler
import com.rywent.pixelhabit.presentation.screens.settings.components.ExportState
import com.rywent.pixelhabit.presentation.screens.settings.components.ImportState
import com.rywent.pixelhabit.ui.theme.AppearancePreferences
import com.rywent.pixelhabit.ui.theme.ThemeMode
import com.rywent.pixelhabit.ui.theme.HomeHeaderOptions
import com.rywent.pixelhabit.presentation.screens.home.normalizeDisplayName
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val application: Application,
    private val backupManager: BackupManager,
    private val userRepository: UserRepository,
    private val habitNotificationScheduler: HabitNotificationScheduler,
    private val motivationNotificationScheduler: MotivationNotificationScheduler,
    private val appearance: AppearancePreferences
) : ViewModel() {

    private val userId = UserRepository.DEFAULT_USER_ID
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    val themeMode = appearance.themeMode
    val homeHeader = appearance.homeHeader

    fun setThemeMode(mode: ThemeMode) = appearance.setThemeMode(mode)

    fun setHomeHeader(options: HomeHeaderOptions) = appearance.setHomeHeader(options)

    private var pendingBackup: BackupManager.BackupSnapshot? = null


    fun setDisplayName(name: String) {
        viewModelScope.launch { saveDisplayName(name) }
    }

    suspend fun saveDisplayName(name: String) {
        val displayName = normalizeDisplayName(name)
        require(displayName.isNotEmpty())
        userRepository.updateUserName(userId, displayName)
    }

    init {
        viewModelScope.launch {
            userRepository.getUserFlow(userId).collect { user ->
                _uiState.update { it.copy(displayName = user?.name.orEmpty()) }
            }
        }
        loadSettings()
    }

    fun toggleHabitReminders(enabled: Boolean) {
        _uiState.update { it.copy(habitRemindersEnabled = enabled) }
        viewModelScope.launch {
            userRepository.updateHabitRemindersEnabled(userId, enabled)
            habitNotificationScheduler.refreshHabitReminders()
        }
    }

    fun toggleStreakNotifications(enabled: Boolean) {
        _uiState.update { it.copy(streakNotificationsEnabled = enabled) }
        viewModelScope.launch {
            userRepository.updateStreakNotificationsEnabled(userId, enabled)
        }
    }

    fun toggleMotivation(enabled: Boolean) {
        _uiState.update { it.copy(motivationEnabled = enabled) }
        viewModelScope.launch {
            userRepository.updateMotivationEnabled(userId, enabled)
            motivationNotificationScheduler.refreshNotifications()
        }
    }

    fun exportData() {
        viewModelScope.launch {
            _uiState.update { it.copy(exportState = ExportState.Loading) }

            val result = backupManager.exportAllData()

            _uiState.update {
                if (result.success) {
                    it.copy(exportState = ExportState.Success(result.fileName ?: "pixelhabit_backup.json"))
                } else {
                    it.copy(exportState = ExportState.Error(result.message))
                }
            }

            kotlinx.coroutines.delay(4000)
            _uiState.update { it.copy(exportState = ExportState.Idle) }
        }
    }

    fun importData(uri: Uri) {
        viewModelScope.launch {
            pendingBackup = null
            _uiState.update { it.copy(importState = ImportState.Loading) }

            try {
                val (backup, summary) = withContext(Dispatchers.IO) {
                    val content = application.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read the backup file.")
                    val backup = backupManager.parseBackup(content)
                    backup to backup.toSummary()
                }
                pendingBackup = backup
                _uiState.update { it.copy(importState = ImportState.ReadyForImport(summary)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(importState = ImportState.Error(e.localizedMessage ?: "Failed to read file"))
                }
            }
        }
    }

    fun cancelImport() {
        pendingBackup = null
        _uiState.update { it.copy(importState = ImportState.Idle) }
    }

    fun onAboutClicked() {
        _uiState.update { it.copy(showAboutSheet = true) }
    }

    fun onDismissAbout() {
        _uiState.update { it.copy(showAboutSheet = false) }
    }

    private fun BackupManager.BackupSnapshot.toSummary() = BackupSummary(
        metadata = BackupMetadata(version, exportDate),
        users = users.map {
            BackupUser(it.id, it.name, it.currentStreak, it.bestStreak, it.createdAt, it.lastActiveAt)
        },
        lifestyles = lifestyles.map {
            BackupLifestyle(it.id, it.name, it.description, it.iconPath, it.category, it.isActive)
        },
        habits = habits.map {
            BackupHabit(
                it.id, it.name, it.description, it.frequency, it.timeOfDay, it.currentStreak,
                it.bestStreak, it.weeklyDone, it.weeklyGoal, it.lifestyleName.ifBlank { null }
            )
        },
        completions = completions.filter { it.completed }
            .groupingBy { it.date }.eachCount()
            .map { (date, count) -> BackupCompletion(date, count) }
            .sortedByDescending { it.date },
        quests = quests.map {
            BackupQuest(
                it.id, it.name, it.description, it.totalDays, it.currentDay, it.daysLeft,
                it.isCompleted, it.completionPercent
            )
        },
        focusSessionCount = focusSessions.size,
        focusPresetCount = focusPresets.size
    )

    fun applyImport() {
        val backup = pendingBackup ?: return
        pendingBackup = null
        _uiState.update { it.copy(importState = ImportState.Loading) }

        viewModelScope.launch {
            val result = backupManager.restore(backup)
            val state = if (result.success) ImportState.Success else ImportState.Error(result.message)
            _uiState.update { it.copy(importState = state) }
            if (result.success) {
                loadSettings()
                habitNotificationScheduler.refreshHabitReminders()
                motivationNotificationScheduler.refreshNotifications()
            }

            kotlinx.coroutines.delay(4000)
            _uiState.update {
                if (it.importState == state) it.copy(importState = ImportState.Idle) else it
            }
        }
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val (habitReminders, streakNotifications, motivation) =
                userRepository.getNotificationSettings(userId)
            _uiState.update {
                it.copy(
                    habitRemindersEnabled = habitReminders,
                    streakNotificationsEnabled = streakNotifications,
                    motivationEnabled = motivation
                )
            }
        }
    }
}

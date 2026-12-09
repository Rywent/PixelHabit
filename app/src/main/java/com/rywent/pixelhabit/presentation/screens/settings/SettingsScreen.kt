package com.rywent.pixelhabit.presentation.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rywent.pixelhabit.presentation.screens.about.AboutScreen
import com.rywent.pixelhabit.presentation.components.habit.HabitStarter
import com.rywent.pixelhabit.presentation.navigation.Screen
import com.rywent.pixelhabit.presentation.navigation.navigateSafely
import com.rywent.pixelhabit.presentation.screens.settings.components.BackupPanel
import com.rywent.pixelhabit.presentation.screens.home.limitDisplayName
import com.rywent.pixelhabit.presentation.screens.home.WelcomeScreen
import com.rywent.pixelhabit.presentation.screens.home.ThemePicker
import com.rywent.pixelhabit.presentation.screens.home.normalizeDisplayName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    onCheckUpdates: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val homeHeader by viewModel.homeHeader.collectAsStateWithLifecycle()
    var showBackupPanel by remember { mutableStateOf(false) }
    var showNameEditor by rememberSaveable { mutableStateOf(false) }
    var nameDraft by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val appVersion = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.importData(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SettingsCategory(title = "Notifications")
            }

            item {
                SettingsSwitchOption(
                    icon = Icons.Default.Notifications,
                    title = "Habit Reminders",
                    subtitle = "Get reminded about habits at scheduled times",
                    checked = uiState.habitRemindersEnabled,
                    onCheckedChange = { viewModel.toggleHabitReminders(it) }
                )
            }

            item {
                SettingsSwitchOption(
                    icon = Icons.Default.Whatshot,
                    title = "Streak Notifications",
                    subtitle = "Get notified when you achieve or lose a streak",
                    checked = uiState.streakNotificationsEnabled,
                    onCheckedChange = { viewModel.toggleStreakNotifications(it) }
                )
            }

            item {
                SettingsSwitchOption(
                    icon = Icons.Default.AutoAwesome,
                    title = "Motivational Messages",
                    subtitle = "Daily messages around 9:00 and 19:00",
                    checked = uiState.motivationEnabled,
                    onCheckedChange = { viewModel.toggleMotivation(it) }
                )
            }

            item {
                SettingsOption(
                    icon = Icons.Default.Tune,
                    title = "Android notification settings",
                    subtitle = "Manage permissions, sound, and channels",
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                SettingsCategory(title = "Profile")
            }

            item {
                SettingsOption(
                    icon = Icons.Default.Person,
                    title = "Display name",
                    subtitle = uiState.displayName.ifBlank { "Set your name" },
                    onClick = {
                        nameDraft = uiState.displayName
                        showNameEditor = true
                    }
                )
            }

            item {
                SettingsSwitchOption(
                    icon = Icons.Default.WavingHand,
                    title = "Personal greeting",
                    subtitle = "Use your name in the Home greeting",
                    checked = homeHeader.personalGreeting,
                    onCheckedChange = { viewModel.setHomeHeader(homeHeader.copy(personalGreeting = it)) }
                )
            }

            item {
                SettingsSwitchOption(
                    icon = Icons.Default.Schedule,
                    title = "Time-of-day greeting",
                    subtitle = "Change the Home greeting throughout the day",
                    checked = homeHeader.timedGreeting,
                    onCheckedChange = { viewModel.setHomeHeader(homeHeader.copy(timedGreeting = it)) }
                )
            }

            item {
                SettingsSwitchOption(
                    icon = Icons.Default.Today,
                    title = "Show date on Home",
                    checked = homeHeader.showDate,
                    onCheckedChange = { viewModel.setHomeHeader(homeHeader.copy(showDate = it)) }
                )
            }

            item {
                SettingsOption(
                    icon = Icons.Default.AutoAwesome,
                    title = "Welcome guide",
                    onClick = { navController.navigateSafely(Screen.WelcomeGuide.route) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                SettingsCategory(title = "General")
            }

            item {
                SettingsOption(
                    icon = Icons.Default.Palette,
                    title = "App theme",
                    subtitle = themeMode.label,
                    onClick = { navController.navigateSafely(Screen.AppTheme.route) }
                )
            }

            item {
                SettingsBackupOption(
                    onClick = { showBackupPanel = true }
                )
            }
            item {
                SettingsOption(
                    icon = Icons.Default.SystemUpdate,
                    title = "Check for updates",
                    subtitle = "GitHub Releases",
                    onClick = onCheckUpdates
                )
            }
            item {
                SettingsOption(
                    icon = Icons.Default.Info,
                    title = "About",
                    subtitle = appVersion?.let { "Version $it" },
                    onClick = { viewModel.onAboutClicked() }
                )
            }
        }
    }

    if(uiState.showAboutSheet){
        AboutScreen({viewModel.onDismissAbout()})
    }

    if (showNameEditor) {
        AlertDialog(
            onDismissRequest = { showNameEditor = false },
            title = { Text("Display name") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = limitDisplayName(it) },
                    label = { Text("Display name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = normalizeDisplayName(nameDraft).isNotEmpty(),
                    onClick = {
                        viewModel.setDisplayName(nameDraft)
                        showNameEditor = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameEditor = false }) { Text("Cancel") }
            }
        )
    }

    BackupPanel(
        isVisible = showBackupPanel,
        onDismiss = { showBackupPanel = false },
        onExport = { viewModel.exportData() },
        onImportFileSelected = { importLauncher.launch("application/json") },
        exportState = uiState.exportState,
        importState = uiState.importState,
        onApplyImport = { viewModel.applyImport() },
        onCancelImport = { viewModel.cancelImport() }
    )
}

@Composable
internal fun WelcomeGuideScreen(
    paddingValues: PaddingValues,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
    onCreateHabit: (HabitStarter) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val homeHeader by viewModel.homeHeader.collectAsStateWithLifecycle()

    WelcomeScreen(
        themeMode = themeMode,
        onThemeSelected = viewModel::setThemeMode,
        homeHeader = homeHeader,
        onHomeHeaderChange = viewModel::setHomeHeader,
        modifier = Modifier.consumeWindowInsets(paddingValues),
        initialName = uiState.displayName,
        onDismiss = onDismiss
    ) { name, starter ->
        viewModel.saveDisplayName(name)
        if (starter != null) onCreateHabit(starter) else onDismiss()
    }
}

@Composable
internal fun ThemeSettingsScreen(viewModel: SettingsViewModel, onDismiss: () -> Unit) {
    val selected by viewModel.themeMode.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(colors.background, tween(360), label = "Theme background")
    val foreground by animateColorAsState(colors.onBackground, tween(360), label = "Theme text")
    Surface(modifier = Modifier.fillMaxSize(), color = background, contentColor = foreground) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                ThemePicker(selected, viewModel::setThemeMode)
            }
        }
    }
}

@Composable
fun SettingsBackupOption(
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text("Backup & Restore", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                Text("Save or restore your habit data", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsSwitchOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }

}

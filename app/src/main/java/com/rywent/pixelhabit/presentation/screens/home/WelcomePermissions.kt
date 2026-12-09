package com.rywent.pixelhabit.presentation.screens.home

import android.Manifest
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
internal fun WelcomePermissions() {
    val context = LocalContext.current
    val notifications = remember(context) { NotificationManagerCompat.from(context) }
    val alarmManager = remember(context) { context.getSystemService(AlarmManager::class.java) }
    val supportsExactPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var notificationsEnabled by remember { mutableStateOf(notifications.areNotificationsEnabled()) }
    var exactEnabled by remember { mutableStateOf(false) }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsEnabled = notifications.areNotificationsEnabled()
        exactEnabled = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager?.canScheduleExactAlarms() == true
    }

    val requestNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notificationsEnabled = notifications.areNotificationsEnabled()
    }

    fun openSettings(intent: Intent) {
        error = try {
            context.startActivity(intent)
            false
        } catch (_: ActivityNotFoundException) {
            true
        } catch (_: SecurityException) {
            true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Reminders", style = MaterialTheme.typography.displaySmall)
        Text(
            "Get a nudge when a habit is due. You can set this up later.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PermissionCard(
            icon = Icons.Rounded.Notifications,
            title = "Notifications",
            description = "Show reminders for the habits you schedule.",
            enabled = notificationsEnabled,
            action = if (!askedNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "Allow" else "Open settings",
            onRequest = {
                if (!askedNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    askedNotifications = true
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openSettings(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }
        )
        if (supportsExactPermission) {
            PermissionCard(
                icon = Icons.Rounded.Alarm,
                title = "Exact reminders",
                description = "Deliver a scheduled reminder at the time you picked.",
                enabled = exactEnabled,
                action = "Open settings",
                onRequest = {
                    openSettings(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            "package:${context.packageName}".toUri()
                        )
                    )
                }
            )
        }
        if (error) {
            Text("Couldn’t open Android settings.", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    action: String,
    onRequest: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerHigh, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    color = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            if (enabled) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary)
                    Text("Allowed", color = colors.primary, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                FilledTonalButton(onClick = onRequest) { Text(action) }
            }
        }
    }
}

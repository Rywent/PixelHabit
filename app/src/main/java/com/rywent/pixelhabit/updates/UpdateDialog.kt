package com.rywent.pixelhabit.updates

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.rywent.pixelhabit.R
import kotlin.math.roundToInt

@Composable
internal fun UpdateDialog(
    state: UpdateState,
    viewModel: UpdateViewModel,
    onRestart: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val confirmation = (state as? UpdateState.Installing)?.confirmation
    var installAllowed by remember { mutableStateOf(viewModel.canInstall) }
    var settingsError by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        installAllowed = viewModel.canInstall
    }
    LaunchedEffect(confirmation) {
        if (confirmation != null) {
            viewModel.confirmationOpened()
            try {
                context.startActivity(confirmation)
            } catch (_: ActivityNotFoundException) {
                viewModel.confirmationFailed()
            } catch (_: SecurityException) {
                viewModel.confirmationFailed()
            }
        }
    }

    val title = when (state) {
        UpdateState.Checking -> "Checking for updates"
        UpdateState.Current -> "You’re up to date"
        is UpdateState.Available -> "PixelHabit v${state.release.version}"
        is UpdateState.Downloading -> "Downloading update"
        is UpdateState.Ready -> "Ready to install"
        is UpdateState.Installing -> "Installing update"
        is UpdateState.Installed -> "Updated to v${state.version}"
        is UpdateState.Failed -> "Update unavailable"
    }

    Dialog(
        onDismissRequest = viewModel::dismiss,
        properties = DialogProperties(
            dismissOnBackPress = state !is UpdateState.Installing,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerHigh,
                tonalElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.update_illustration),
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(width = 116.dp, height = 88.dp)
                    )
                    Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)

                    val detail = when (state) {
                        UpdateState.Checking -> "Looking for the latest stable release."
                        UpdateState.Current -> "You already have the latest version of PixelHabit."
                        is UpdateState.Available -> "Install this update over PixelHabit to keep your habits and progress."
                        is UpdateState.Downloading -> null
                        is UpdateState.Ready -> state.message ?: if (installAllowed) {
                            "Confirm the installation in Android. Your data stays on this device."
                        } else {
                            "Allow PixelHabit to install apps in Android settings, then return here."
                        }
                        is UpdateState.Installing -> "Follow the Android installer. If PixelHabit closes, open it again when the update finishes."
                        is UpdateState.Installed -> "Your habits and progress are ready."
                        is UpdateState.Failed -> state.message
                    }
                    if (detail != null) {
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    when (state) {
                        UpdateState.Checking, is UpdateState.Installing -> {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                strokeCap = StrokeCap.Round
                            )
                        }
                        is UpdateState.Downloading -> {
                            val fraction = (state.bytes.toDouble() / state.release.asset.size).toFloat().coerceIn(0f, 1f)
                            val animated by animateFloatAsState(fraction, tween(220), label = "Download progress")
                            LinearProgressIndicator(
                                progress = { animated },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                "${(fraction * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary
                            )
                        }
                        else -> Unit
                    }

                    if (settingsError) {
                        Text("Couldn’t open Android settings.", color = scheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    val action: Pair<String, () -> Unit>? = when (state) {
                        UpdateState.Current -> "Done" to viewModel::dismiss
                        is UpdateState.Available -> "Download update" to { viewModel.download(state.release) }
                        is UpdateState.Ready -> if (installAllowed) {
                            "Install update" to { viewModel.install(state.update) }
                        } else {
                            "Open Android settings" to {
                                settingsError = try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                                    )
                                    false
                                } catch (_: ActivityNotFoundException) {
                                    true
                                } catch (_: SecurityException) {
                                    true
                                }
                            }
                        }
                        is UpdateState.Failed -> "Try again" to {
                            if (state.release != null) viewModel.download(state.release) else viewModel.checkNow()
                        }
                        is UpdateState.Installed -> "Restart PixelHabit" to onRestart
                        else -> null
                    }
                    if (action != null) {
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = action.second
                        ) { Text(action.first) }
                    }
                    if (state != UpdateState.Current && state !is UpdateState.Installing) {
                        TextButton(onClick = viewModel::dismiss, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                when (state) {
                                    is UpdateState.Downloading -> "Cancel download"
                                    is UpdateState.Installed -> "Continue"
                                    is UpdateState.Available, is UpdateState.Ready -> "Later"
                                    else -> "Close"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

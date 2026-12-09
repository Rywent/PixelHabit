package com.rywent.pixelhabit.presentation.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.R
import com.rywent.pixelhabit.presentation.components.habit.HabitStarter
import com.rywent.pixelhabit.presentation.screens.home.components.WelcomeHeader
import com.rywent.pixelhabit.ui.theme.HomeHeaderOptions
import com.rywent.pixelhabit.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

private enum class WelcomeStep { Intro, Name, Theme, Reminders, Home }

@Composable
internal fun WelcomeScreen(
    themeMode: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    homeHeader: HomeHeaderOptions,
    onHomeHeaderChange: (HomeHeaderOptions) -> Unit,
    modifier: Modifier = Modifier,
    initialName: String = "",
    onDismiss: (() -> Unit)? = null,
    onFinish: suspend (String, HabitStarter?) -> Unit
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    val steps = WelcomeStep.entries
    val step = steps[stepIndex]
    val displayName = normalizeDisplayName(name)
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val pages = rememberSaveableStateHolder()
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(colors.background, tween(360), label = "Welcome background")
    val foreground by animateColorAsState(colors.onBackground, tween(360), label = "Welcome text")
    val onBack: () -> Unit = {
        if (!saving) {
            focusManager.clearFocus()
            if (stepIndex > 0) stepIndex-- else onDismiss?.invoke()
        }
    }
    val finish: (HabitStarter?) -> Unit = { starter ->
        if (!saving && stepIndex == WelcomeStep.Home.ordinal && displayName.isNotEmpty()) {
            focusManager.clearFocus()
            saving = true
            saveError = false
            scope.launch {
                try {
                    onFinish(displayName, starter)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    saveError = true
                } finally {
                    saving = false
                }
            }
        }
    }
    val advance: () -> Unit = {
        if (!saving && step.ordinal == stepIndex &&
            (step != WelcomeStep.Name || displayName.isNotEmpty())
        ) {
            if (step == WelcomeStep.Home) {
                finish(HabitStarter.Blank)
            } else {
                focusManager.clearFocus()
                stepIndex++
            }
        }
    }

    BackHandler(enabled = stepIndex > 0, onBack = onBack)

    Surface(modifier = modifier.fillMaxSize(), color = background, contentColor = foreground) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp)
            ) {
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    if (stepIndex > 0 || onDismiss != null) {
                        IconButton(
                            onClick = onBack,
                            enabled = !saving,
                            modifier = Modifier.align(Alignment.CenterStart)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = "${stepIndex + 1} / ${steps.size}",
                        modifier = Modifier.align(Alignment.CenterEnd).clearAndSetSemantics {
                            contentDescription = "Step ${stepIndex + 1} of ${steps.size}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant
                    )
                }

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(tween(190)) + slideInHorizontally(tween(230)) { direction * it / 12 })
                            .togetherWith(fadeOut(tween(120)) + slideOutHorizontally(tween(180)) { -direction * it / 16 })
                    },
                    label = "Welcome page"
                ) { page ->
                    pages.SaveableStateProvider(page.name) {
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                    .heightIn(min = maxHeight)
                                    .padding(top = if (page == WelcomeStep.Intro) 10.dp else 24.dp, bottom = 16.dp)
                            ) {
                                when (page) {
                                    WelcomeStep.Intro -> WelcomeIntro()
                                    WelcomeStep.Name -> WelcomeName(
                                        name = name,
                                        onNameChange = { name = limitDisplayName(it) },
                                        onContinue = advance
                                    )
                                    WelcomeStep.Theme -> ThemePicker(themeMode, onThemeSelected)
                                    WelcomeStep.Reminders -> WelcomePermissions()
                                    WelcomeStep.Home -> WelcomeHome(
                                        name = displayName,
                                        options = homeHeader,
                                        onChange = onHomeHeaderChange,
                                        canPickHabit = !saving,
                                        onPickHabit = { finish(it) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (saveError && step == WelcomeStep.Home) {
                    Text(
                        text = "Couldn’t save your profile. Try again.",
                        color = colors.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                Button(
                    onClick = advance,
                    enabled = !saving && (step != WelcomeStep.Name || displayName.isNotEmpty()),
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = 10.dp, bottom = if (step == WelcomeStep.Home) 0.dp else 16.dp)
                        .heightIn(min = 60.dp),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                saving -> "Saving…"
                                step == WelcomeStep.Home && onDismiss != null -> "Create a habit"
                                step == WelcomeStep.Home -> "Create your first habit"
                                else -> "Continue"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null
                        )
                    }
                }
                if (step == WelcomeStep.Home) {
                    TextButton(
                        onClick = { finish(null) },
                        enabled = !saving,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { Text(if (onDismiss == null) "Go to Home" else "Done") }
                }
            }
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun WelcomeIntro() {
    val colors = MaterialTheme.colorScheme
    val wordmark = remember {
        FontFamily(
            Font(
                resId = R.font.gflex_variable,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(800),
                    FontVariation.width(110f)
                )
            )
        )
    }

    Text("Welcome to", style = MaterialTheme.typography.headlineSmall)
    Text(
        text = "PixelHabit",
        style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = wordmark,
            fontWeight = FontWeight.ExtraBold
        ),
        color = colors.primary
    )
    Spacer(Modifier.height(20.dp))
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = 380.dp).fillMaxWidth().aspectRatio(968f / 606f)) {
            Icon(
                painter = painterResource(R.drawable.welcome_accent),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                tint = colors.primaryContainer
            )
            Icon(
                painter = painterResource(R.drawable.welcome_outline),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                tint = colors.onSurface
            )
        }
    }
    Spacer(Modifier.height(22.dp))
    Text(
        text = "Build a routine that fits your day.",
        style = MaterialTheme.typography.headlineSmall
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = "Read whenever you like, aim for three workouts a week, or take on a 14-day quest.",
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onSurfaceVariant
    )
}

@Composable
private fun WelcomeName(name: String, onNameChange: (String) -> Unit, onContinue: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("What should we call you?", style = MaterialTheme.typography.displaySmall)
        Text(
            text = "This name appears in your Home greeting.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Display name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onContinue() }),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WelcomeHome(
    name: String,
    options: HomeHeaderOptions,
    onChange: (HomeHeaderOptions) -> Unit,
    canPickHabit: Boolean,
    onPickHabit: (HabitStarter) -> Unit
) {
    val now = ZonedDateTime.now()
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Make Home yours", style = MaterialTheme.typography.displaySmall)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Try a habit", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (starter in listOf(HabitStarter.Reading, HabitStarter.Walking, HabitStarter.Water)) {
                    SuggestionChip(
                        onClick = { onPickHabit(starter) },
                        enabled = canPickHabit,
                        label = { Text(starter.habitName) },
                        icon = { Icon(starter.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainer
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Home preview",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
                WelcomeHeader(
                    greeting = if (options.timedGreeting) greetingForHour(now.hour) else "Welcome",
                    name = if (options.personalGreeting) name else "",
                    subtitle = if (options.showDate) homeDateLabel(now.toLocalDate()) else null
                )
            }
        }
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow) {
            Column {
                WelcomeSwitch(Icons.Rounded.PersonOutline, "Use your name", options.personalGreeting) {
                    onChange(options.copy(personalGreeting = it))
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                WelcomeSwitch(Icons.Rounded.Schedule, "Match the time of day", options.timedGreeting) {
                    onChange(options.copy(timedGreeting = it))
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                WelcomeSwitch(Icons.Rounded.Today, "Show the date", options.showDate) {
                    onChange(options.copy(showDate = it))
                }
            }
        }
    }
}

@Composable
private fun WelcomeSwitch(icon: ImageVector, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = colors.surfaceContainerLow)
    )
}

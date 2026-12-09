package com.rywent.pixelhabit

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rywent.pixelhabit.notifications.habit.HabitNotificationScheduler
import com.rywent.pixelhabit.notifications.motivation.MotivationNotificationScheduler
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.presentation.components.MainBottomNavigationBar
import com.rywent.pixelhabit.presentation.navigation.AppNavigation
import com.rywent.pixelhabit.presentation.navigation.Screen
import com.rywent.pixelhabit.presentation.navigation.isMainRoute
import com.rywent.pixelhabit.presentation.screens.focus.FocusImmersiveHolder
import com.rywent.pixelhabit.presentation.screens.home.WelcomeScreen
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.StatisticsPeriod
import com.rywent.pixelhabit.ui.theme.PixelHabitTheme
import com.rywent.pixelhabit.ui.theme.AppearancePreferences
import com.rywent.pixelhabit.widgets.HabitWidgetDestination
import dagger.hilt.android.AndroidEntryPoint
import androidx.core.net.toUri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var habitNotificationScheduler: HabitNotificationScheduler
    @Inject
    lateinit var motivationNotificationScheduler: MotivationNotificationScheduler
    @Inject
    lateinit var appearance: AppearancePreferences
    @Inject
    lateinit var userRepository: UserRepository
    private val widgetDestination = MutableStateFlow<HabitWidgetDestination?>(null)
    private val showWelcome = MutableStateFlow<Boolean?>(null)

    companion object {
        private const val TAG = "MainActivity"
        private const val NOTIFICATION_PERMISSION_CODE = 1001
    }

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d(TAG, "POST_NOTIFICATIONS permission granted")
            requestExactAlarmPermission()
        } else {
            Log.w(TAG, "POST_NOTIFICATIONS permission denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readWidgetDestination(intent)

        val onboarding = getSharedPreferences("onboarding", MODE_PRIVATE)
        lifecycleScope.launch {
            val user = userRepository.ensureDefaultUser()
            showWelcome.value = !onboarding.getBoolean("complete", false) &&
                (user.name.isBlank() || user.name == UserRepository.DEFAULT_USER_NAME)
        }

        setContent {
            val themeMode by appearance.themeMode.collectAsStateWithLifecycle()
            val darkTheme = themeMode.isDark(isSystemInDarkTheme())
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            PixelHabitTheme(darkTheme = darkTheme) {
                val welcome by showWelcome.collectAsStateWithLifecycle()
                when (welcome) {
                    null -> {
                        Surface(modifier = Modifier.fillMaxSize()) {}
                        return@PixelHabitTheme
                    }
                    true -> {
                        WelcomeScreen(themeMode, appearance::setThemeMode) { name ->
                            lifecycleScope.launch {
                                userRepository.updateUserName(UserRepository.DEFAULT_USER_ID, name)
                                onboarding.edit().putBoolean("complete", true).apply()
                                showWelcome.value = false
                            }
                        }
                        return@PixelHabitTheme
                    }
                    false -> Unit
                }
                LaunchedEffect(Unit) {
                    requestNotificationPermission()
                    habitNotificationScheduler.refreshHabitReminders()
                    motivationNotificationScheduler.refreshNotifications()
                }
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        AnimatedVisibility(
                            visible = isMainRoute(currentRoute) && !FocusImmersiveHolder.isImmersive,
                            enter = slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = tween(
                                    durationMillis = 150,
                                    easing = FastOutSlowInEasing
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 150,
                                    easing = FastOutSlowInEasing
                                )
                            ),
                            exit = slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = tween(
                                    durationMillis = 150,
                                    easing = FastOutSlowInEasing
                                )
                            ) + fadeOut(
                                animationSpec = tween(
                                    durationMillis = 150,
                                    easing = FastOutSlowInEasing
                                )
                            )
                        ) {
                            MainBottomNavigationBar(navController = navController)
                        }
                    }
                ) { innerPadding ->
                    AppNavigation(
                        navController = navController,
                        paddingValues = innerPadding
                    )
                    LaunchedEffect(navController) {
                        widgetDestination.filterNotNull().collect { destination ->
                            widgetDestination.value = null
                            val route = when (destination) {
                                HabitWidgetDestination.Streak -> Screen.Home.route
                                HabitWidgetDestination.Week -> Screen.WeekStatistics.route
                                HabitWidgetDestination.Activity ->
                                    Screen.WeekStatistics.forPeriod(StatisticsPeriod.THIS_MONTH.name)
                            }
                            navController.navigate(route) {
                                popUpTo(Screen.Home.route) {}
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readWidgetDestination(intent)
    }

    private fun readWidgetDestination(intent: Intent) {
        val destination = HabitWidgetDestination.fromAction(intent.action) ?: return
        widgetDestination.value = destination
        intent.action = null
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Log.d(TAG, "Exact alarms not needed on this Android version")
            return
        }

        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (!alarmManager.canScheduleExactAlarms()) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = "package:$packageName".toUri()
                }
                startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open exact alarm settings", e)
            }
        } else {
            Log.d(TAG, "Exact alarms permission already granted")
        }
    }
}

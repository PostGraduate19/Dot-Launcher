package dev.yourname.dotlauncher

import android.Manifest
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.yourname.dotlauncher.data.*
import dev.yourname.dotlauncher.service.AppTimerForegroundService
import dev.yourname.dotlauncher.ui.gate.ConsciousLaunchGate
import dev.yourname.dotlauncher.ui.gate.RetroActionButton
import dev.yourname.dotlauncher.ui.home.HomeScreen
import dev.yourname.dotlauncher.ui.settings.OpenMeteoClient
import dev.yourname.dotlauncher.ui.theme.FontProfiles
import dev.yourname.dotlauncher.ui.theme.PixelIconLibrary
import dev.yourname.dotlauncher.ui.theme.RetroThemes
import kotlinx.coroutines.launch
import java.time.LocalDate

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String
)

class MainActivity : ComponentActivity() {

    private var launcherApps: LauncherApps? = null
    private val appsState = mutableStateOf<List<InstalledApp>>(emptyList())
    private val refreshTrigger = mutableIntStateOf(0)

    private val pkgCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) = reloadApps()
        override fun onPackageAdded(packageName: String, user: android.os.UserHandle) = reloadApps()
        override fun onPackageChanged(packageName: String, user: android.os.UserHandle) = reloadApps()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) = reloadApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) = reloadApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val safePrefs = getSharedPreferences("safe_mode", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastStart = safePrefs.getLong("last_start", 0L)
        val rapidCount = if (now - lastStart < 4000L) safePrefs.getInt("rapid_count", 0) + 1 else 0
        safePrefs.edit().putLong("last_start", now).putInt("rapid_count", rapidCount).apply()
        val inSafeMode = rapidCount >= 2

        launcherApps = getSystemService(LAUNCHER_APPS_SERVICE) as? LauncherApps
        runCatching { launcherApps?.registerCallback(pkgCallback) }
        reloadApps()

        val db = AppDatabase.get(this)
        val dao = db.appControlDao()
        val settingsStore = SettingsStore(this)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color(0xFF0A0A0A))) {
                if (inSafeMode) {
                    SafeModeScreen(
                        onResumeNormal = {
                            safePrefs.edit().putInt("rapid_count", 0).apply()
                            recreate()
                        },
                        onSwitchHome = { openDefaultHomeSettings() }
                    )
                    return@MaterialTheme
                }

                val scope = rememberCoroutineScope()
                val settings by settingsStore.settingsFlow.collectAsState(initial = LauncherSettings())
                val rules by dao.observeAllRules().collectAsState(initial = emptyList())
                val today = remember(refreshTrigger.intValue) { LocalDate.now().toString() }
                val dailyUsageList by dao.observeDailyUsageForDate(today).collectAsState(initial = emptyList())

                val rulesByPkg = remember(rules) { rules.associateBy { it.packageName } }
                val usageByPkg = remember(dailyUsageList) { dailyUsageList.associateBy { it.packageName } }
                val palette = remember(
                    settings.themeId,
                    settings.followSun,
                    settings.cachedWeather,
                    settings.lcdTint,
                    settings.lcdContrast
                ) {
                    RetroThemes.resolve(
                        themeId = settings.themeId,
                        followSun = settings.followSun,
                        sunriseIso = settings.cachedWeather?.sunriseIso,
                        sunsetIso = settings.cachedWeather?.sunsetIso,
                        tintAmount = settings.lcdTint,
                        contrastAmount = settings.lcdContrast
                    )
                }
                val fontProfile = remember(settings.fontId) { FontProfiles.byId(settings.fontId) }

                // Hide or show the Android notification/status bar live
                LaunchedEffect(settings.hideNotificationBar) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    if (settings.hideNotificationBar) {
                        controller.hide(WindowInsetsCompat.Type.statusBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.statusBars())
                    }
                }

                var pendingGateApp by remember { mutableStateOf<InstalledApp?>(null) }
                var calendarEvents by remember { mutableStateOf<List<CalendarEventItem>>(emptyList()) }
                var pulse by remember { mutableStateOf(DevicePulseTracker.recordUnlockAndComputePulse(this)) }
                var hasCalendarPerm by remember { mutableStateOf(CalendarRepository.hasCalendarPermission(this)) }
                var hasStepPerm by remember { mutableStateOf(DevicePulseTracker.hasStepPermission(this)) }
                var hasUsagePerm by remember { mutableStateOf(checkUsageStatsPermission()) }
                var hasOverlayPerm by remember { mutableStateOf(Settings.canDrawOverlays(this)) }

                val calendarPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasCalendarPerm = granted
                    if (granted) {
                        scope.launch {
                            calendarEvents = CalendarRepository.loadRecentAndUpcomingEvents(this@MainActivity)
                        }
                    }
                }

                val stepPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasStepPerm = granted
                    if (granted) {
                        DevicePulseTracker.sampleStepSensorOnce(this@MainActivity) { pulse = it }
                    }
                }

                LaunchedEffect(refreshTrigger.intValue, hasCalendarPerm, hasStepPerm, settings.showCalendarTab) {
                    hasUsagePerm = checkUsageStatsPermission()
                    hasOverlayPerm = Settings.canDrawOverlays(this@MainActivity)
                    hasCalendarPerm = CalendarRepository.hasCalendarPermission(this@MainActivity)
                    hasStepPerm = DevicePulseTracker.hasStepPermission(this@MainActivity)
                    pulse = DevicePulseTracker.recordUnlockAndComputePulse(this@MainActivity)
                    if (hasStepPerm) {
                        DevicePulseTracker.sampleStepSensorOnce(this@MainActivity) { pulse = it }
                    }
                    if (hasCalendarPerm && settings.showCalendarTab) {
                        calendarEvents = CalendarRepository.loadRecentAndUpcomingEvents(this@MainActivity)
                    }
                }

                val gateApp = pendingGateApp
                if (gateApp != null) {
                    val rule = rulesByPkg[gateApp.packageName]
                    val usage = usageByPkg[gateApp.packageName] ?: DailyAppUsageEntity(gateApp.packageName, today)
                    val isEssential = rule?.isEssential == true
                    val requireCode = rule?.requireCodeOverride ?: if (isEssential) {
                        settings.requireCodeEssential
                    } else {
                        settings.requireCodeNonEssential
                    }

                    ConsciousLaunchGate(
                        appName = rule?.customLabel ?: gateApp.label,
                        iconKey = rule?.pixelIconKey ?: PixelIconLibrary.autoDetectIconKey(gateApp.packageName, gateApp.label),
                        palette = palette,
                        fontProfile = fontProfile,
                        requireCode = requireCode,
                        askSessionLimit = rule?.askSessionLimitOnOpen ?: true,
                        dailyLimitMinutes = rule?.dailyLimitMinutes,
                        usedSecondsToday = usage.usedSeconds,
                        extraSecondsGranted = usage.extraSecondsGranted,
                        extensionsUsedToday = usage.extensionsUsedToday,
                        onCancel = { pendingGateApp = null },
                        onLaunchApproved = { sessionMinutes, usedExtensionNow ->
                            scope.launch {
                                if (usedExtensionNow && sessionMinutes != null) {
                                    val granted = dao.tryConsumeExtension(
                                        packageName = gateApp.packageName,
                                        dateKey = today,
                                        extraSeconds = sessionMinutes * 60,
                                        maxExtensions = DailyAppUsageEntity.MAX_DAILY_EXTENSIONS
                                    )
                                    if (!granted) {
                                        pendingGateApp = null
                                        return@launch
                                    }
                                }
                                pendingGateApp = null
                                launchWithOptionalTimer(
                                    app = gateApp,
                                    sessionMinutes = sessionMinutes,
                                    dailyLimitMinutes = rule?.dailyLimitMinutes
                                )
                            }
                        }
                    )
                } else {
                    HomeScreen(
                        palette = palette,
                        fontProfile = fontProfile,
                        settings = settings,
                        installedApps = appsState.value,
                        rulesByPkg = rulesByPkg,
                        usageByPkg = usageByPkg,
                        calendarEvents = calendarEvents,
                        pulse = pulse,
                        hasCalendarPermission = hasCalendarPerm,
                        hasStepPermission = hasStepPerm,
                        hasUsagePermission = hasUsagePerm,
                        hasOverlayPermission = hasOverlayPerm,
                        onRequestCalendarPermission = {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        },
                        onRequestStepPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            }
                        },
                        onOpenUsageSettings = {
                            runCatching { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                        },
                        onOpenOverlaySettings = {
                            runCatching {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                )
                            }
                        },
                        onOpenHomeSettings = { openDefaultHomeSettings() },
                        onAppTapped = { app ->
                            val rule = rulesByPkg[app.packageName]
                            val isEssential = rule?.isEssential == true
                            val requireCode = rule?.requireCodeOverride ?: if (isEssential) {
                                settings.requireCodeEssential
                            } else {
                                settings.requireCodeNonEssential
                            }
                            val needsGate = requireCode ||
                                (rule?.askSessionLimitOnOpen ?: true) ||
                                (rule?.dailyLimitMinutes != null)

                            if (needsGate) {
                                pendingGateApp = app
                            } else {
                                launchAppDirect(app)
                            }
                        },
                        onUpdateRule = { updated -> scope.launch { dao.upsertRule(updated) } },
                        onSelectThemeMode = { mode -> scope.launch { settingsStore.setThemeMode(mode) } },
                        onSelectTheme = { id -> scope.launch { settingsStore.setTheme(id) } },
                        onSelectFont = { id -> scope.launch { settingsStore.setFont(id) } },
                        onChangeFontScale = { s -> scope.launch { settingsStore.setFontScale(s) } },
                        onToggleHideNotificationBar = { h -> scope.launch { settingsStore.setHideNotificationBar(h) } },
                        onToggleFollowSun = { v -> scope.launch { settingsStore.setFollowSun(v) } },
                        onChangeTint = { v -> scope.launch { settingsStore.setLcdTint(v) } },
                        onChangeContrast = { v -> scope.launch { settingsStore.setLcdContrast(v) } },
                        onToggleCodeNonEssential = { v -> scope.launch { settingsStore.setCodeNonEssential(v) } },
                        onToggleCodeEssential = { v -> scope.launch { settingsStore.setCodeEssential(v) } },
                        onToggleShowTelemetry = { v -> scope.launch { settingsStore.setShowTelemetry(v) } },
                        onToggleShowMedia = { v -> scope.launch { settingsStore.setShowMedia(v) } },
                        onToggleShowWidgetDeck = { v -> scope.launch { settingsStore.setShowWidgetDeck(v) } },
                        onToggleShowCalendarTab = { v -> scope.launch { settingsStore.setShowCalendarTab(v) } },
                        onToggleShowHabitsTab = { v -> scope.launch { settingsStore.setShowHabitsTab(v) } },
                        onToggleShowTodoTab = { v -> scope.launch { settingsStore.setShowTodoTab(v) } },
                        onToggleShowNotesTab = { v -> scope.launch { settingsStore.setShowNotesTab(v) } },
                        onSelectWidgetTab = { tab -> scope.launch { settingsStore.setActiveWidgetTab(tab) } },
                        onTogglePinnedMiniApp = { key -> scope.launch { settingsStore.togglePinnedMiniApp(key) } },
                        onToggleDndEnabled = { v -> scope.launch { settingsStore.setDndEnabled(v) } },
                        onSelectDndMode = { m -> scope.launch { settingsStore.setDndMode(m) } },
                        onToggleDndDelay = { v -> scope.launch { settingsStore.setDndDelayEnabled(v) } },
                        onSelectDndDelayMinutes = { m -> scope.launch { settingsStore.setDndDelayMinutes(m) } },
                        onToggleDndPriority = { v -> scope.launch { settingsStore.setDndPriorityEnabled(v) } },
                        onAddPriorityContact = { c -> scope.launch { settingsStore.addPriorityContact(c) } },
                        onRemovePriorityContact = { c -> scope.launch { settingsStore.removePriorityContact(c) } },
                        onToggleDndRepeatThree = { v -> scope.launch { settingsStore.setDndRepeatThreeEnabled(v) } },
                        onSaveHabits = { list -> scope.launch { settingsStore.saveHabits(list) } },
                        onSaveTodos = { list -> scope.launch { settingsStore.saveTodos(list) } },
                        onSaveNote = { text -> scope.launch { settingsStore.saveNote(text) } },
                        onCitySelected = { city ->
                            scope.launch {
                                settingsStore.saveCity(city)
                                OpenMeteoClient.fetchWeather(city)?.let { settingsStore.saveWeather(it) }
                            }
                        },
                        onAddExtraZone = { city -> scope.launch { settingsStore.addExtraZone(city) } },
                        onClearExtraZones = { scope.launch { settingsStore.clearExtraZones() } },
                        onRefreshWeather = {
                            scope.launch {
                                settings.savedCity?.let { city ->
                                    OpenMeteoClient.fetchWeather(city)?.let { settingsStore.saveWeather(it) }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshTrigger.intValue++
    }

    override fun onPause() {
        DevicePulseTracker.markHomePause(this)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window?.decorView?.invalidate()
    }

    override fun onDestroy() {
        runCatching { launcherApps?.unregisterCallback(pkgCallback) }
        super.onDestroy()
    }

    private fun reloadApps() {
        val list = runCatching {
            launcherApps?.getActivityList(null, Process.myUserHandle())
                .orEmpty()
                .filter { it.applicationInfo?.packageName != packageName }
                .mapNotNull { info ->
                    val pkg = info.applicationInfo?.packageName ?: return@mapNotNull null
                    val cls = info.componentName?.className ?: ""
                    val title = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    InstalledApp(packageName = pkg, activityName = cls, label = title)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
        appsState.value = list
    }

    private fun launchWithOptionalTimer(app: InstalledApp, sessionMinutes: Int?, dailyLimitMinutes: Int?) {
        val hasTimer = (sessionMinutes != null && sessionMinutes > 0) || dailyLimitMinutes != null
        if (hasTimer && checkUsageStatsPermission()) {
            runCatching {
                val svcIntent = Intent(this, AppTimerForegroundService::class.java).apply {
                    putExtra(AppTimerForegroundService.EXTRA_PACKAGE, app.packageName)
                    putExtra(AppTimerForegroundService.EXTRA_SESSION_SECONDS, sessionMinutes?.times(60) ?: -1)
                    putExtra(AppTimerForegroundService.EXTRA_DAILY_LIMIT_MIN, dailyLimitMinutes ?: -1)
                }
                ContextCompat.startForegroundService(this, svcIntent)
            }
        }
        launchAppDirect(app)
    }

    private fun launchAppDirect(app: InstalledApp) {
        val launched = runCatching {
            launcherApps?.startMainActivity(
                ComponentName(app.packageName, app.activityName),
                Process.myUserHandle(),
                null,
                null
            )
            true
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                packageManager.getLaunchIntentForPackage(app.packageName)?.let { startActivity(it) }
            }
        }
    }

    private fun checkUsageStatsPermission(): Boolean = runCatching {
        val appOps = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            packageName
        )
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    private fun openDefaultHomeSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
    }
}

@Composable
private fun SafeModeScreen(onResumeNormal: () -> Unit, onSwitchHome: () -> Unit) {
    val palette = RetroThemes.PitchBlackAmoled
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("DOT-LAUNCHER SAFE MODE", color = Color.White, fontSize = 20.sp, fontFamily = FontFamily.Monospace)
        Text(
            "Detected repeated rapid restarts. You can resume DOT-LAUNCHER or switch back to your stock launcher.",
            color = Color.LightGray,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )
        RetroActionButton("RESUME DOT-LAUNCHER", palette, Modifier.fillMaxWidth(), onClick = onResumeNormal)
        RetroActionButton("SWITCH DEFAULT HOME APP", palette, Modifier.fillMaxWidth(), onClick = onSwitchHome)
    }
}

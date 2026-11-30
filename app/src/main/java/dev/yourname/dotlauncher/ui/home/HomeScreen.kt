package dev.yourname.dotlauncher.ui.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yourname.dotlauncher.InstalledApp
import dev.yourname.dotlauncher.data.*
import dev.yourname.dotlauncher.service.CalmNotificationListenerService
import dev.yourname.dotlauncher.ui.apps.MiniAppHostScreen
import dev.yourname.dotlauncher.ui.apps.RetroMiniApps
import dev.yourname.dotlauncher.ui.gate.RetroActionButton
import dev.yourname.dotlauncher.ui.settings.OpenMeteoClient
import dev.yourname.dotlauncher.ui.settings.SavedCity
import dev.yourname.dotlauncher.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    settings: LauncherSettings,
    installedApps: List<InstalledApp>,
    rulesByPkg: Map<String, AppRuleEntity>,
    usageByPkg: Map<String, DailyAppUsageEntity>,
    calendarEvents: List<CalendarEventItem>,
    pulse: DevicePulseSnapshot,
    hasCalendarPermission: Boolean,
    hasStepPermission: Boolean,
    hasUsagePermission: Boolean,
    hasOverlayPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    onRequestStepPermission: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onAppTapped: (InstalledApp) -> Unit,
    onUpdateRule: (AppRuleEntity) -> Unit,
    onSelectThemeMode: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectFont: (String) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onToggleHideNotificationBar: (Boolean) -> Unit,
    onToggleFollowSun: (Boolean) -> Unit,
    onChangeTint: (Float) -> Unit,
    onChangeContrast: (Float) -> Unit,
    onToggleCodeNonEssential: (Boolean) -> Unit,
    onToggleCodeEssential: (Boolean) -> Unit,
    onToggleShowTelemetry: (Boolean) -> Unit,
    onToggleShowMedia: (Boolean) -> Unit,
    onToggleShowWidgetDeck: (Boolean) -> Unit,
    onToggleShowCalendarTab: (Boolean) -> Unit,
    onToggleShowHabitsTab: (Boolean) -> Unit,
    onToggleShowTodoTab: (Boolean) -> Unit,
    onToggleShowNotesTab: (Boolean) -> Unit,
    onSelectWidgetTab: (String) -> Unit,
    onTogglePinnedMiniApp: (String) -> Unit,
    onToggleDndEnabled: (Boolean) -> Unit,
    onSelectDndMode: (String) -> Unit,
    onToggleDndDelay: (Boolean) -> Unit,
    onSelectDndDelayMinutes: (Int) -> Unit,
    onToggleDndPriority: (Boolean) -> Unit,
    onAddPriorityContact: (String) -> Unit,
    onRemovePriorityContact: (String) -> Unit,
    onToggleDndRepeatThree: (Boolean) -> Unit,
    onSaveHabits: (List<DailyHabit>) -> Unit,
    onSaveTodos: (List<TodoItem>) -> Unit,
    onSaveNote: (String) -> Unit,
    onCitySelected: (SavedCity) -> Unit,
    onAddExtraZone: (SavedCity) -> Unit,
    onClearExtraZones: () -> Unit,
    onRefreshWeather: () -> Unit
) {
    val context = LocalContext.current
    var activeScreen by remember { mutableStateOf("HOME") }
    var activeMiniAppKey by remember { mutableStateOf<String?>(null) }
    var editingApp by remember { mutableStateOf<InstalledApp?>(null) }
    val scale = settings.fontScale

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            batteryPct = readBatteryPercent(context)
            delay(15_000L)
        }
    }

    val totalScreenMinutesToday = remember(usageByPkg) {
        usageByPkg.values.sumOf { it.usedSeconds } / 60
    }

    val availableTabs = remember(
        settings.showCalendarTab,
        settings.showHabitsTab,
        settings.showTodoTab,
        settings.showNotesTab
    ) {
        buildList {
            if (settings.showCalendarTab) add("EVENTS")
            if (settings.showHabitsTab) add("HABITS")
            if (settings.showTodoTab) add("TO-DO")
            if (settings.showNotesTab) add("NOTES")
        }
    }
    val currentDeckTab = if (settings.activeWidgetTab in availableTabs) {
        settings.activeWidgetTab
    } else {
        availableTabs.firstOrNull() ?: ""
    }
    val isDeckVisible = settings.showWidgetDeck && availableTabs.isNotEmpty()
    val essentialsCap = if (isDeckVisible) 20 else 32

    val essentials = remember(installedApps, rulesByPkg, essentialsCap) {
        val pinned = installedApps
            .filter { rulesByPkg[it.packageName]?.isEssential == true && rulesByPkg[it.packageName]?.isHidden != true }
            .sortedBy { rulesByPkg[it.packageName]?.essentialOrder ?: 999 }
            .take(essentialsCap)
        if (pinned.isEmpty()) installedApps.take(6) else pinned
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .let { if (settings.hideNotificationBar) it else it.statusBarsPadding() }
            .navigationBarsPadding()
    ) {
        val miniKey = activeMiniAppKey
        if (miniKey != null) {
            MiniAppHostScreen(
                appKey = miniKey,
                palette = palette,
                fontProfile = fontProfile,
                onClose = { activeMiniAppKey = null }
            )
            return@Box
        }

        when (activeScreen) {
            "HOME" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    // 1. Retro LCD Micro-Grid Time, Date & Boxless Battery Bar Icon
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surface)
                            .border(1.dp, palette.border)
                            .drawBehind {
                                val step = 6.dp.toPx()
                                val dotColor = palette.border.copy(alpha = 0.42f)
                                var x = step / 2f
                                while (x < size.width) {
                                    var y = step / 2f
                                    while (y < size.height) {
                                        drawRect(
                                            color = dotColor,
                                            topLeft = Offset(x, y),
                                            size = Size(1.5.dp.toPx(), 1.5.dp.toPx())
                                        )
                                        y += step
                                    }
                                    x += step
                                }
                            }
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis)),
                                    color = palette.primaryText,
                                    fontSize = FontProfiles.scaledSp(fontProfile.baseClockSizeSp, scale),
                                    fontWeight = fontProfile.clockWeight,
                                    fontFamily = fontProfile.headlineFamily,
                                    letterSpacing = FontProfiles.spSpacing(1.2f, fontProfile)
                                )
                                Spacer(Modifier.height(2.dp))
                                val dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis)).uppercase()
                                val cityStr = settings.savedCity?.name?.uppercase() ?: "SET CITY"
                                val weatherStr = settings.cachedWeather?.summary()?.uppercase() ?: "--"
                                Text(
                                    text = "$dateStr • $cityStr $weatherStr",
                                    color = palette.secondaryText,
                                    fontSize = FontProfiles.scaledSp(10.5f, scale),
                                    fontFamily = fontProfile.fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable {
                                        if (settings.savedCity == null) activeScreen = "SETTINGS" else onRefreshWeather()
                                    }
                                )
                            }

                            // Pure boxless pixel battery bar icon (no percentage, no border box)
                            PixelBatteryIconOnly(
                                percent = batteryPct,
                                palette = palette,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    // 2. 3-Section Unified Telemetry Box with Dotted Dividers & Square Slider Dots
                    if (settings.showTelemetryRow) {
                        Spacer(Modifier.height(8.dp))
                        UnifiedTelemetryBox(
                            palette = palette,
                            fontProfile = fontProfile,
                            fontScale = scale,
                            nowMillis = nowMillis,
                            extraZones = settings.extraZones,
                            pulse = pulse,
                            totalScreenMinutesToday = totalScreenMinutesToday,
                            hasStepPermission = hasStepPermission,
                            onRequestStepPermission = onRequestStepPermission
                        )
                    }

                    // 3. Optional Compact Audio Control Bar
                    if (settings.showMediaBar) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surface)
                                .border(1.dp, palette.border)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PixelIconCanvas("music", palette.primaryText, Modifier.size(14.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "AUDIO",
                                    color = palette.secondaryText,
                                    fontSize = FontProfiles.scaledSp(10f, scale),
                                    fontFamily = fontProfile.fontFamily
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MediaKeyChip("<<", palette, fontProfile) {
                                    DevicePulseTracker.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                }
                                MediaKeyChip("PLAY/PAUSE", palette, fontProfile) {
                                    DevicePulseTracker.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                }
                                MediaKeyChip(">>", palette, fontProfile) {
                                    DevicePulseTracker.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // 4. Unified Switch-Tab Widget Deck
                    if (isDeckVisible) {
                        HomeWidgetDeck(
                            palette = palette,
                            fontProfile = fontProfile,
                            fontScale = scale,
                            tabs = availableTabs,
                            activeTab = currentDeckTab,
                            onSelectTab = onSelectWidgetTab,
                            calendarEvents = calendarEvents,
                            hasCalendarPermission = hasCalendarPermission,
                            onRequestCalendarPermission = onRequestCalendarPermission,
                            habits = settings.habits,
                            onSaveHabits = onSaveHabits,
                            todos = settings.todos,
                            onSaveTodos = onSaveTodos,
                            noteText = settings.scratchpadNote,
                            onSaveNote = onSaveNote
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    // 5. Essentials Section Header + Tactile 2-Column App Keys
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ESSENTIALS (${essentials.size}/$essentialsCap)",
                            color = palette.secondaryText,
                            fontSize = FontProfiles.scaledSp(10f, scale),
                            fontFamily = fontProfile.headlineFamily
                        )
                        Text(
                            text = "HOLD KEY TO EDIT",
                            color = palette.secondaryText,
                            fontSize = FontProfiles.scaledSp(9f, scale),
                            fontFamily = fontProfile.fontFamily
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = essentials,
                            key = { idx, app -> "${app.packageName}:${app.activityName}#$idx" }
                        ) { _, app ->
                            val rule = rulesByPkg[app.packageName]
                            val usedMin = (usageByPkg[app.packageName]?.usedSeconds ?: 0) / 60
                            val limitBadge = rule?.dailyLimitMinutes?.let { "${usedMin}/${it}M" }
                                ?: if (usedMin > 0) "${usedMin}M" else ""
                            val iconKey = rule?.pixelIconKey ?: PixelIconLibrary.autoDetectIconKey(app.packageName, app.label)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                                    .border(1.dp, palette.border)
                                    .combinedClickable(
                                        onClick = { onAppTapped(app) },
                                        onLongClick = { editingApp = app }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PixelIconCanvas(
                                    iconKey = iconKey,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = rule?.customLabel ?: app.label,
                                    color = palette.primaryText,
                                    fontSize = FontProfiles.scaledSp(12f, scale),
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontProfile.fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (limitBadge.isNotEmpty()) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = limitBadge,
                                        color = palette.secondaryText,
                                        fontSize = FontProfiles.scaledSp(9f, scale),
                                        fontFamily = fontProfile.fontFamily
                                    )
                                }
                            }
                        }
                    }

                    // 6. Clean Borderless Bottom Bar: SETTINGS (Left) | Pinned Mini Icons | APPS (Right)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SETTINGS",
                            color = palette.primaryText,
                            fontSize = FontProfiles.scaledSp(12f, scale),
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontProfile.headlineFamily,
                            letterSpacing = FontProfiles.spSpacing(1.0f, fontProfile),
                            modifier = Modifier
                                .clickable { activeScreen = "SETTINGS" }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        )

                        // Pinned Tool & Game Mini-Icons beside APPS
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pinnedList = RetroMiniApps.all.filter { it.key in settings.pinnedMiniApps }
                            pinnedList.forEach { mini ->
                                PixelIconCanvas(
                                    iconKey = mini.key,
                                    tint = palette.primaryText,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .clickable { activeMiniAppKey = mini.key }
                                )
                            }

                            Text(
                                text = "APPS",
                                color = palette.primaryText,
                                fontSize = FontProfiles.scaledSp(12f, scale),
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontProfile.headlineFamily,
                                letterSpacing = FontProfiles.spSpacing(1.0f, fontProfile),
                                modifier = Modifier
                                    .clickable { activeScreen = "DRAWER" }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }
            }

            "DRAWER" -> {
                AppDrawerView(
                    palette = palette,
                    fontProfile = fontProfile,
                    fontScale = scale,
                    installedApps = installedApps,
                    rulesByPkg = rulesByPkg,
                    usageByPkg = usageByPkg,
                    onBack = { activeScreen = "HOME" },
                    onAppTapped = onAppTapped,
                    onLongPressApp = { editingApp = it }
                )
            }

            "SETTINGS" -> {
                SettingsView(
                    palette = palette,
                    fontProfile = fontProfile,
                    settings = settings,
                    hasCalendarPermission = hasCalendarPermission,
                    hasStepPermission = hasStepPermission,
                    hasUsagePermission = hasUsagePermission,
                    hasOverlayPermission = hasOverlayPermission,
                    onBack = { activeScreen = "HOME" },
                    onOpenMiniApp = { key -> activeMiniAppKey = key },
                    onTogglePinnedMiniApp = onTogglePinnedMiniApp,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectTheme = onSelectTheme,
                    onSelectFont = onSelectFont,
                    onChangeFontScale = onChangeFontScale,
                    onToggleHideNotificationBar = onToggleHideNotificationBar,
                    onToggleFollowSun = onToggleFollowSun,
                    onChangeTint = onChangeTint,
                    onChangeContrast = onChangeContrast,
                    onToggleCodeNonEssential = onToggleCodeNonEssential,
                    onToggleCodeEssential = onToggleCodeEssential,
                    onToggleShowTelemetry = onToggleShowTelemetry,
                    onToggleShowMedia = onToggleShowMedia,
                    onToggleShowWidgetDeck = onToggleShowWidgetDeck,
                    onToggleShowCalendarTab = onToggleShowCalendarTab,
                    onToggleShowHabitsTab = onToggleShowHabitsTab,
                    onToggleShowTodoTab = onToggleShowTodoTab,
                    onToggleShowNotesTab = onToggleShowNotesTab,
                    onToggleDndEnabled = onToggleDndEnabled,
                    onSelectDndMode = onSelectDndMode,
                    onToggleDndDelay = onToggleDndDelay,
                    onSelectDndDelayMinutes = onSelectDndDelayMinutes,
                    onToggleDndPriority = onToggleDndPriority,
                    onAddPriorityContact = onAddPriorityContact,
                    onRemovePriorityContact = onRemovePriorityContact,
                    onToggleDndRepeatThree = onToggleDndRepeatThree,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onRequestStepPermission = onRequestStepPermission,
                    onOpenUsageSettings = onOpenUsageSettings,
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    onOpenHomeSettings = onOpenHomeSettings,
                    onCitySelected = onCitySelected,
                    onAddExtraZone = onAddExtraZone,
                    onClearExtraZones = onClearExtraZones
                )
            }
        }

        editingApp?.let { app ->
            val currentRule = rulesByPkg[app.packageName] ?: AppRuleEntity(packageName = app.packageName)
            PerAppRuleDialog(
                app = app,
                rule = currentRule,
                palette = palette,
                fontProfile = fontProfile,
                fontScale = scale,
                onDismiss = { editingApp = null },
                onSave = { updated ->
                    onUpdateRule(updated)
                    editingApp = null
                }
            )
        }
    }
}

private fun readBatteryPercent(context: Context): Int {
    return runCatching {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
    }.getOrDefault(100)
}

@Composable
private fun PixelBatteryIconOnly(
    percent: Int,
    palette: LauncherPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 28.dp, height = 13.dp)) {
        val stroke = 1.5.dp.toPx()
        val nubW = 2.5.dp.toPx()
        val bodyW = size.width - nubW
        drawRect(
            color = palette.primaryText,
            topLeft = Offset.Zero,
            size = Size(bodyW, size.height),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        drawRect(
            color = palette.primaryText,
            topLeft = Offset(bodyW, size.height * 0.28f),
            size = Size(nubW, size.height * 0.44f)
        )
        val blocks = ((percent + 12) / 25).coerceIn(0, 4)
        val innerPad = 2.5.dp.toPx()
        val gap = 1.5.dp.toPx()
        val availW = bodyW - innerPad * 2 - gap * 3
        val blockW = (availW / 4f).coerceAtLeast(1f)
        val blockH = size.height - innerPad * 2
        for (i in 0 until blocks) {
            drawRect(
                color = palette.primaryText,
                topLeft = Offset(innerPad + i * (blockW + gap), innerPad),
                size = Size(blockW, blockH)
            )
        }
    }
}

// =========================================================================
// 3-SECTION UNIFIED TELEMETRY BOX WITH DOTTED DIVIDERS & SQUARE SLIDER DOTS
// =========================================================================
@Composable
private fun UnifiedTelemetryBox(
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    fontScale: Float,
    nowMillis: Long,
    extraZones: List<SavedCity>,
    pulse: DevicePulseSnapshot,
    totalScreenMinutesToday: Int,
    hasStepPermission: Boolean,
    onRequestStepPermission: () -> Unit
) {
    var timeSlide by remember { mutableIntStateOf(0) }
    var healthSlide by remember { mutableIntStateOf(0) }
    var usageSlide by remember { mutableIntStateOf(0) }

    val timePages = remember(nowMillis, extraZones) {
        buildList {
            val localStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
            add("LOCAL" to localStr)
            extraZones.forEach { city ->
                val zTime = runCatching {
                    ZonedDateTime.now(ZoneId.of(city.timezone))
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                }.getOrDefault("--:--")
                add(city.name.uppercase().take(6) to zTime)
            }
        }
    }
    val safeTimeIdx = timeSlide % timePages.size

    val healthPages = listOf(
        "STEPS" to "${pulse.stepsToday}",
        "KCAL" to "${pulse.estimatedCalories}"
    )

    val breakH = pulse.longestBreakMinutes / 60
    val breakM = pulse.longestBreakMinutes % 60
    val breakStr = if (breakH > 0) "${breakH}H ${breakM}M" else "${breakM}M"

    val scrH = totalScreenMinutesToday / 60
    val scrM = totalScreenMinutesToday % 60
    val scrStr = if (scrH > 0) "${scrH}H ${scrM}M" else "${scrM}M"

    val usagePages = listOf(
        "BREAK" to breakStr,
        "SCREEN" to scrStr
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(palette.surface)
            .border(1.dp, palette.border)
    ) {
        // Section 1: Local Time / World Clocks
        TelemetrySectionSlot(
            label = timePages[safeTimeIdx].first,
            value = timePages[safeTimeIdx].second,
            pageCount = timePages.size,
            currentPage = safeTimeIdx,
            palette = palette,
            fontProfile = fontProfile,
            fontScale = fontScale,
            onCyclePage = { timeSlide = (safeTimeIdx + 1) % timePages.size },
            modifier = Modifier.weight(1f)
        )

        DottedVerticalDivider(palette)

        // Section 2: Steps / Calories
        TelemetrySectionSlot(
            label = healthPages[healthSlide].first,
            value = healthPages[healthSlide].second,
            pageCount = healthPages.size,
            currentPage = healthSlide,
            palette = palette,
            fontProfile = fontProfile,
            fontScale = fontScale,
            onCyclePage = {
                if (!hasStepPermission) {
                    onRequestStepPermission()
                } else {
                    healthSlide = (healthSlide + 1) % healthPages.size
                }
            },
            modifier = Modifier.weight(1f)
        )

        DottedVerticalDivider(palette)

        // Section 3: Longest Break / Screen Time
        TelemetrySectionSlot(
            label = usagePages[usageSlide].first,
            value = usagePages[usageSlide].second,
            pageCount = usagePages.size,
            currentPage = usageSlide,
            palette = palette,
            fontProfile = fontProfile,
            fontScale = fontScale,
            onCyclePage = { usageSlide = (usageSlide + 1) % usagePages.size },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DottedVerticalDivider(palette: LauncherPalette) {
    Canvas(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
    ) {
        drawLine(
            color = palette.border,
            start = Offset(0f, 0f),
            end = Offset(0f, size.height),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
        )
    }
}

@Composable
private fun TelemetrySectionSlot(
    label: String,
    value: String,
    pageCount: Int,
    currentPage: Int,
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    fontScale: Float,
    onCyclePage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .pointerInput(pageCount, currentPage) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragAccum) > 12f) {
                            onCyclePage()
                        }
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                    }
                )
            }
            .clickable(onClick = onCyclePage)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = palette.secondaryText,
            fontSize = FontProfiles.scaledSp(9f, fontScale),
            fontFamily = fontProfile.fontFamily,
            maxLines = 1
        )
        Text(
            text = value,
            color = palette.primaryText,
            fontSize = FontProfiles.scaledSp(12f, fontScale),
            fontWeight = FontWeight.Bold,
            fontFamily = fontProfile.headlineFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // Square Slider Dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { idx ->
                val active = idx == currentPage
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(if (active) palette.primaryText else palette.background)
                        .border(1.dp, palette.border)
                )
            }
        }
    }
}

// =========================================================================
// UNIFIED SWITCH-TAB WIDGET DECK WITH PIXEL PENCIL ICON
// =========================================================================
@Composable
private fun HomeWidgetDeck(
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    fontScale: Float,
    tabs: List<String>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    calendarEvents: List<CalendarEventItem>,
    hasCalendarPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    habits: List<DailyHabit>,
    onSaveHabits: (List<DailyHabit>) -> Unit,
    todos: List<TodoItem>,
    onSaveTodos: (List<TodoItem>) -> Unit,
    noteText: String,
    onSaveNote: (String) -> Unit
) {
    var isEditingHabits by remember { mutableStateOf(false) }
    var isAddingTodo by remember { mutableStateOf(false) }
    var newTodoDraft by remember { mutableStateOf("") }
    var isEditingNote by remember { mutableStateOf(false) }
    var noteDraft by remember(noteText) { mutableStateOf(noteText) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(1.dp, palette.border)
    ) {
        Row(modifier = Modifier.fillMaxWidth().background(palette.background)) {
            tabs.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) palette.surface else palette.background)
                        .border(0.5.dp, palette.border)
                        .clickable {
                            isEditingHabits = false
                            isAddingTodo = false
                            isEditingNote = false
                            onSelectTab(tab)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
                        color = if (selected) palette.primaryText else palette.secondaryText,
                        fontSize = FontProfiles.scaledSp(10f, fontScale),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = fontProfile.headlineFamily
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(10.dp)) {
            when (activeTab) {
                "EVENTS" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SCHEDULE",
                            color = palette.secondaryText,
                            fontSize = FontProfiles.scaledSp(10f, fontScale),
                            fontFamily = fontProfile.fontFamily
                        )
                        PixelPencilButton(
                            active = false,
                            palette = palette,
                            onClick = onRequestCalendarPermission
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (!hasCalendarPermission) {
                        RetroActionButton("CONNECT CALENDAR", palette, fontProfile = fontProfile, onClick = onRequestCalendarPermission)
                    } else if (calendarEvents.isEmpty()) {
                        Text("No upcoming events.", color = palette.secondaryText, fontSize = FontProfiles.scaledSp(11f, fontScale), fontFamily = fontProfile.fontFamily)
                    } else {
                        calendarEvents.take(3).forEach { ev ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ev.formattedTime(), color = palette.secondaryText, fontSize = FontProfiles.scaledSp(10f, fontScale), fontFamily = fontProfile.fontFamily)
                                Spacer(Modifier.width(8.dp))
                                Text(ev.title, color = palette.primaryText, fontSize = FontProfiles.scaledSp(11f, fontScale), fontFamily = fontProfile.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                "HABITS" -> {
                    val todayStr = remember { LocalDate.now().toString() }
                    val doneCount = habits.count { it.isDoneToday(todayStr) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$doneCount OF ${habits.size}", color = palette.secondaryText, fontSize = FontProfiles.scaledSp(10f, fontScale), fontFamily = fontProfile.fontFamily)
                        PixelPencilButton(
                            active = isEditingHabits,
                            palette = palette,
                            onClick = { isEditingHabits = !isEditingHabits }
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    if (isEditingHabits) {
                        habits.forEachIndexed { index, habit ->
                            var draftTitle by remember(habit.id, habit.title) { mutableStateOf(habit.title) }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = draftTitle,
                                    onValueChange = { updatedText ->
                                        draftTitle = updatedText
                                        onSaveHabits(habits.mapIndexed { i, h ->
                                            if (i == index) h.copy(title = updatedText) else h
                                        })
                                    },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.primaryText,
                                        unfocusedTextColor = palette.primaryText,
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.border,
                                        focusedContainerColor = palette.background,
                                        unfocusedContainerColor = palette.background
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (habits.size > 1) {
                                    RetroActionButton("X", palette, fontProfile = fontProfile) {
                                        onSaveHabits(habits.filterIndexed { i, _ -> i != index })
                                    }
                                }
                            }
                        }
                        if (habits.size < 4) {
                            Spacer(Modifier.height(4.dp))
                            RetroActionButton("+ ADD HABIT", palette, Modifier.fillMaxWidth(), fontProfile) {
                                val nextId = (habits.maxOfOrNull { it.id } ?: 0) + 1
                                onSaveHabits(habits + DailyHabit(nextId, "New daily habit"))
                            }
                        }
                    } else {
                        habits.forEach { habit ->
                            val done = habit.isDoneToday(todayStr)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveHabits(habits.map {
                                            if (it.id == habit.id) it.copy(completedDate = if (done) "" else todayStr) else it
                                        })
                                    }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .background(if (done) palette.primaryText else palette.background)
                                        .border(1.dp, palette.border),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) Text("✓", color = palette.background, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = habit.title,
                                    color = if (done) palette.secondaryText else palette.primaryText,
                                    fontSize = FontProfiles.scaledSp(11f, fontScale),
                                    fontFamily = fontProfile.fontFamily,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                "TO-DO" -> {
                    val openCount = todos.count { !it.isDone }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$openCount OPEN", color = palette.secondaryText, fontSize = FontProfiles.scaledSp(10f, fontScale), fontFamily = fontProfile.fontFamily)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (todos.any { it.isDone }) {
                                Text(
                                    text = "[CLEAR]",
                                    color = palette.secondaryText,
                                    fontSize = FontProfiles.scaledSp(10f, fontScale),
                                    fontFamily = fontProfile.fontFamily,
                                    modifier = Modifier.clickable { onSaveTodos(todos.filterNot { it.isDone }) }
                                )
                            }
                            PixelPencilButton(
                                active = isAddingTodo,
                                palette = palette,
                                onClick = { isAddingTodo = !isAddingTodo }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    if (isAddingTodo) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newTodoDraft,
                                onValueChange = { newTodoDraft = it },
                                placeholder = { Text("Task...", color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = palette.primaryText,
                                    unfocusedTextColor = palette.primaryText,
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.border,
                                    focusedContainerColor = palette.background,
                                    unfocusedContainerColor = palette.background
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            RetroActionButton("ADD", palette, fontProfile = fontProfile) {
                                val trimmed = newTodoDraft.trim()
                                if (trimmed.isNotEmpty()) {
                                    onSaveTodos(todos + TodoItem(System.currentTimeMillis(), trimmed, false))
                                    newTodoDraft = ""
                                    isAddingTodo = false
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    if (todos.isEmpty()) {
                        Text("No tasks yet. Tap pencil icon to add.", color = palette.secondaryText, fontSize = FontProfiles.scaledSp(11f, fontScale), fontFamily = fontProfile.fontFamily)
                    } else {
                        todos.take(4).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveTodos(todos.map { if (it.id == item.id) it.copy(isDone = !it.isDone) else it })
                                    }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .background(if (item.isDone) palette.primaryText else palette.background)
                                        .border(1.dp, palette.border),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isDone) Text("✓", color = palette.background, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.text,
                                    color = if (item.isDone) palette.secondaryText else palette.primaryText,
                                    fontSize = FontProfiles.scaledSp(11f, fontScale),
                                    fontFamily = fontProfile.fontFamily,
                                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                "NOTES" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SCRATCHPAD", color = palette.secondaryText, fontSize = FontProfiles.scaledSp(10f, fontScale), fontFamily = fontProfile.fontFamily)
                        PixelPencilButton(
                            active = isEditingNote,
                            palette = palette,
                            onClick = {
                                if (isEditingNote) onSaveNote(noteDraft)
                                isEditingNote = !isEditingNote
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    if (isEditingNote) {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = { Text("Jot down a note...", color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily) },
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.primaryText,
                                unfocusedTextColor = palette.primaryText,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.background,
                                unfocusedContainerColor = palette.background
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = noteText.ifBlank { "Empty memo. Tap pencil icon to write." },
                            color = if (noteText.isBlank()) palette.secondaryText else palette.primaryText,
                            fontSize = FontProfiles.scaledSp(11f, fontScale),
                            fontFamily = fontProfile.fontFamily,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().clickable { isEditingNote = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelPencilButton(
    active: Boolean,
    palette: LauncherPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(if (active) palette.primaryText else palette.background)
            .border(1.dp, palette.border)
            .clickable(onClick = onClick)
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelIconCanvas(
            iconKey = "pencil",
            tint = if (active) palette.background else palette.primaryText,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun MediaKeyChip(
    label: String,
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(palette.background)
            .border(1.dp, palette.border)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.primaryText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontProfile.fontFamily
        )
    }
}

// =========================================================================
// ALL APPS DRAWER (SEARCH BAR SHIFTED TO BOTTOM FOR THUMB REACH)
// =========================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerView(
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    fontScale: Float,
    installedApps: List<InstalledApp>,
    rulesByPkg: Map<String, AppRuleEntity>,
    usageByPkg: Map<String, DailyAppUsageEntity>,
    onBack: () -> Unit,
    onAppTapped: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filtered = remember(installedApps, rulesByPkg, query, showHidden) {
        installedApps.filter { app ->
            val hidden = rulesByPkg[app.packageName]?.isHidden == true
            val visibleMatch = if (showHidden) true else !hidden
            val textMatch = query.isBlank() || app.label.contains(query, ignoreCase = true)
            visibleMatch && textMatch
        }.sortedBy { it.label.lowercase() }
    }

    val alphabet = remember { ('A'..'Z').toList() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "< HOME",
                color = palette.primaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 4.dp)
            )
            RetroActionButton(
                label = if (showHidden) "HIDE HIDDEN" else "SHOW HIDDEN",
                palette = palette,
                fontProfile = fontProfile
            ) { showHidden = !showHidden }
        }
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, palette.border)
            ) {
                itemsIndexed(
                    items = filtered,
                    key = { idx, app -> "${app.packageName}:${app.activityName}#$idx" }
                ) { _, app ->
                    val rule = rulesByPkg[app.packageName]
                    val usedMin = (usageByPkg[app.packageName]?.usedSeconds ?: 0) / 60
                    val iconKey = rule?.pixelIconKey ?: PixelIconLibrary.autoDetectIconKey(app.packageName, app.label)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surface)
                            .drawBehind {
                                drawLine(
                                    color = palette.border,
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            .combinedClickable(
                                onClick = { onAppTapped(app) },
                                onLongClick = { onLongPressApp(app) }
                            )
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PixelIconCanvas(iconKey = iconKey, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = buildString {
                                    append(rule?.customLabel ?: app.label)
                                    if (rule?.isEssential == true) append(" ★")
                                    if (rule?.isHidden == true) append(" [HID]")
                                },
                                color = palette.primaryText,
                                fontSize = FontProfiles.scaledSp(13f, fontScale),
                                fontFamily = fontProfile.fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (usedMin > 0 || rule?.dailyLimitMinutes != null) {
                            Text(
                                text = rule?.dailyLimitMinutes?.let { "${usedMin}/${it}M" } ?: "${usedMin}M",
                                color = palette.secondaryText,
                                fontSize = 10.sp,
                                fontFamily = fontProfile.fontFamily
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .fillMaxHeight()
                    .background(palette.surface)
                    .border(1.dp, palette.border)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                alphabet.forEach { letter ->
                    Text(
                        text = letter.toString(),
                        color = palette.secondaryText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontProfile.fontFamily,
                        modifier = Modifier
                            .clickable {
                                val targetIdx = filtered.indexOfFirst {
                                    it.label.uppercase().startsWith(letter)
                                }
                                if (targetIdx >= 0) {
                                    scope.launch { listState.scrollToItem(targetIdx) }
                                }
                            }
                            .padding(horizontal = 2.dp)
                    )
                }
            }
        }

        // Search Bar shifted to bottom of All Apps page
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    "Search ${filtered.size} apps...",
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontFamily = fontProfile.fontFamily
                )
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.primaryText,
                unfocusedTextColor = palette.primaryText,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SettingsSectionBox(
    title: String,
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(1.dp, palette.border)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = palette.primaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontProfile.headlineFamily,
            letterSpacing = FontProfiles.spSpacing(1.0f, fontProfile)
        )
        HorizontalDivider(color = palette.border)
        content()
    }
}

@Composable
private fun SettingsView(
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    settings: LauncherSettings,
    hasCalendarPermission: Boolean,
    hasStepPermission: Boolean,
    hasUsagePermission: Boolean,
    hasOverlayPermission: Boolean,
    onBack: () -> Unit,
    onOpenMiniApp: (String) -> Unit,
    onTogglePinnedMiniApp: (String) -> Unit,
    onSelectThemeMode: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectFont: (String) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onToggleHideNotificationBar: (Boolean) -> Unit,
    onToggleFollowSun: (Boolean) -> Unit,
    onChangeTint: (Float) -> Unit,
    onChangeContrast: (Float) -> Unit,
    onToggleCodeNonEssential: (Boolean) -> Unit,
    onToggleCodeEssential: (Boolean) -> Unit,
    onToggleShowTelemetry: (Boolean) -> Unit,
    onToggleShowMedia: (Boolean) -> Unit,
    onToggleShowWidgetDeck: (Boolean) -> Unit,
    onToggleShowCalendarTab: (Boolean) -> Unit,
    onToggleShowHabitsTab: (Boolean) -> Unit,
    onToggleShowTodoTab: (Boolean) -> Unit,
    onToggleShowNotesTab: (Boolean) -> Unit,
    onToggleDndEnabled: (Boolean) -> Unit,
    onSelectDndMode: (String) -> Unit,
    onToggleDndDelay: (Boolean) -> Unit,
    onSelectDndDelayMinutes: (Int) -> Unit,
    onToggleDndPriority: (Boolean) -> Unit,
    onAddPriorityContact: (String) -> Unit,
    onRemovePriorityContact: (String) -> Unit,
    onToggleDndRepeatThree: (Boolean) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestStepPermission: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onCitySelected: (SavedCity) -> Unit,
    onAddExtraZone: (SavedCity) -> Unit,
    onClearExtraZones: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cityQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SavedCity>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var addingExtraZone by remember { mutableStateOf(false) }
    var priorityContactDraft by remember { mutableStateOf("") }

    var fontMenuExpanded by remember { mutableStateOf(false) }
    var themeMenuExpanded by remember { mutableStateOf(false) }

    val hasNotifAccess = remember {
        val cn = ComponentName(context, CalmNotificationListenerService::class.java).flattenToString()
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(cn) == true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "< BACK TO HOME",
            color = palette.primaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontProfile.headlineFamily,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 4.dp)
        )

        // SECTION 1: DISPLAY, THEME & TYPOGRAPHY (BIG BOX)
        SettingsSectionBox("DISPLAY & THEME", palette, fontProfile) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LIGHT", "AUTO", "DARK").forEach { mode ->
                    RetroActionButton(
                        label = mode,
                        palette = palette,
                        fontProfile = fontProfile,
                        inverted = settings.themeMode == mode,
                        modifier = Modifier.weight(1f)
                    ) { onSelectThemeMode(mode) }
                }
            }

            val activeThemeLabel = RetroThemes.all.firstOrNull { it.id == settings.themeId }?.label ?: "Pitch Black AMOLED"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { themeMenuExpanded = !themeMenuExpanded }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SCREEN PALETTE", color = palette.secondaryText, fontSize = 9.sp, fontFamily = fontProfile.fontFamily)
                    Text(activeThemeLabel, color = palette.primaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = fontProfile.fontFamily)
                }
                Text(if (themeMenuExpanded) "▲" else "▼", color = palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
            }
            if (themeMenuExpanded) {
                RetroThemes.all.forEach { theme ->
                    val selected = theme.id == settings.themeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) palette.primaryText else palette.background)
                            .clickable {
                                onSelectTheme(theme.id)
                                themeMenuExpanded = false
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(theme.label, color = if (selected) palette.background else palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
                        if (selected) Text("✓", color = palette.background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            HorizontalDivider(color = palette.border)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { fontMenuExpanded = !fontMenuExpanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("FONT STYLE", color = palette.secondaryText, fontSize = 9.sp, fontFamily = fontProfile.fontFamily)
                    Text(fontProfile.label, color = palette.primaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = fontProfile.fontFamily)
                }
                Text(if (fontMenuExpanded) "▲" else "▼", color = palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .padding(10.dp)
            ) {
                Text(
                    text = "09:41  DOT-LAUNCHER PREVIEW",
                    color = palette.primaryText,
                    fontSize = FontProfiles.scaledSp(15f, settings.fontScale),
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontProfile.headlineFamily
                )
                Text(
                    text = "The quick brown fox stays focused today.",
                    color = palette.secondaryText,
                    fontSize = FontProfiles.scaledSp(11f, settings.fontScale),
                    fontFamily = fontProfile.fontFamily
                )
            }

            if (fontMenuExpanded) {
                FontProfiles.all.forEach { fp ->
                    val selected = fp.id == settings.fontId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) palette.primaryText else palette.background)
                            .clickable {
                                onSelectFont(fp.id)
                                fontMenuExpanded = false
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(fp.label, color = if (selected) palette.background else palette.primaryText, fontSize = 12.sp, fontFamily = fp.fontFamily)
                        if (selected) Text("✓", color = palette.background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("FONT SIZE", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                    Text("${(settings.fontScale * 100).toInt()}%", color = palette.primaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                }
                Slider(
                    value = settings.fontScale,
                    onValueChange = onChangeFontScale,
                    valueRange = 0.80f..1.30f,
                    colors = SliderDefaults.colors(thumbColor = palette.primaryText, activeTrackColor = palette.primaryText, inactiveTrackColor = palette.border)
                )
            }

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LCD PEA-GREEN TINT", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                    Text("${(settings.lcdTint * 100).toInt()}%", color = palette.primaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                }
                Slider(
                    value = settings.lcdTint,
                    onValueChange = onChangeTint,
                    valueRange = 0f..0.45f,
                    colors = SliderDefaults.colors(thumbColor = palette.primaryText, activeTrackColor = palette.primaryText, inactiveTrackColor = palette.border)
                )
            }

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LCD CONTRAST", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                    Text("${(settings.lcdContrast * 100).toInt()}%", color = palette.primaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                }
                Slider(
                    value = settings.lcdContrast,
                    onValueChange = onChangeContrast,
                    valueRange = 0.50f..1.30f,
                    colors = SliderDefaults.colors(thumbColor = palette.primaryText, activeTrackColor = palette.primaryText, inactiveTrackColor = palette.border)
                )
            }

            RetroActionButton(
                label = "HIDE THE NOTIFICATION BAR: " + if (settings.hideNotificationBar) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                inverted = settings.hideNotificationBar,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleHideNotificationBar(!settings.hideNotificationBar) }
        }

        // SECTION 2: TOOLS
        SettingsSectionBox("TOOLS (PLAY OR PIN TO HOME)", palette, fontProfile) {
            RetroMiniApps.tools.forEach { tool ->
                val pinned = tool.key in settings.pinnedMiniApps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).clickable { onOpenMiniApp(tool.key) }
                    ) {
                        PixelIconCanvas(tool.key, palette.primaryText, Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(tool.title, color = palette.primaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = fontProfile.fontFamily)
                            Text(tool.subtitle, color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroActionButton("OPEN", palette, fontProfile = fontProfile) { onOpenMiniApp(tool.key) }
                        RetroActionButton(if (pinned) "PINNED" else "PIN", palette, fontProfile = fontProfile, inverted = pinned) {
                            onTogglePinnedMiniApp(tool.key)
                        }
                    }
                }
            }
        }

        // SECTION 3: GAMES
        SettingsSectionBox("GAMES (PLAY OR PIN TO HOME)", palette, fontProfile) {
            RetroMiniApps.games.forEach { game ->
                val pinned = game.key in settings.pinnedMiniApps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).clickable { onOpenMiniApp(game.key) }
                    ) {
                        PixelIconCanvas(game.key, palette.primaryText, Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(game.title, color = palette.primaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = fontProfile.fontFamily)
                            Text(game.subtitle, color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroActionButton("PLAY", palette, fontProfile = fontProfile) { onOpenMiniApp(game.key) }
                        RetroActionButton(if (pinned) "PINNED" else "PIN", palette, fontProfile = fontProfile, inverted = pinned) {
                            onTogglePinnedMiniApp(game.key)
                        }
                    }
                }
            }
        }

        // SECTION 4: DND MODE & NOTIFICATION FILTER
        SettingsSectionBox("DND MODE & NOTIFICATION FILTER", palette, fontProfile) {
            RetroActionButton(
                label = "DND GATEKEEPER: " + if (settings.dndEnabled) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                inverted = settings.dndEnabled,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleDndEnabled(!settings.dndEnabled) }

            if (!hasNotifAccess) {
                RetroActionButton(
                    label = "GRANT NOTIFICATION ACCESS FOR DND",
                    palette = palette,
                    fontProfile = fontProfile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("MUTE", "PRIORITY", "NONE").forEach { mode ->
                    RetroActionButton(
                        label = mode,
                        palette = palette,
                        fontProfile = fontProfile,
                        inverted = settings.dndMode == mode,
                        modifier = Modifier.weight(1f)
                    ) { onSelectDndMode(mode) }
                }
            }

            val modeDesc = when (settings.dndMode) {
                "MUTE" -> "Mute: Silent notifications delivered after a 90s delay."
                "PRIORITY" -> "Priority: Only pre-saved priority contacts can notify you."
                else -> "None: Complete shutoff for all notifications & calls (except 3x urgent repeats)."
            }
            Text(modeDesc, color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)

            HorizontalDivider(color = palette.border)

            RetroActionButton(
                label = "1. NOTIFICATION DELAY: " + if (settings.dndDelayEnabled) "ON (${settings.dndDelayMinutes}M)" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                inverted = settings.dndDelayEnabled,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleDndDelay(!settings.dndDelayEnabled) }

            if (settings.dndDelayEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        RetroActionButton(
                            label = "${mins}M",
                            palette = palette,
                            fontProfile = fontProfile,
                            inverted = settings.dndDelayMinutes == mins,
                            modifier = Modifier.weight(1f)
                        ) { onSelectDndDelayMinutes(mins) }
                    }
                }
            }

            RetroActionButton(
                label = "2. PRIORITY CONTACTS ONLY: " + if (settings.dndPriorityEnabled) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                inverted = settings.dndPriorityEnabled,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleDndPriority(!settings.dndPriorityEnabled) }

            if (settings.dndPriorityEnabled || settings.dndMode == "PRIORITY") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = priorityContactDraft,
                        onValueChange = { priorityContactDraft = it },
                        placeholder = { Text("Add contact name...", color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.primaryText,
                            unfocusedTextColor = palette.primaryText,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    RetroActionButton("ADD", palette, fontProfile = fontProfile) {
                        if (priorityContactDraft.isNotBlank()) {
                            onAddPriorityContact(priorityContactDraft)
                            priorityContactDraft = ""
                        }
                    }
                }
                settings.dndPriorityContacts.forEach { contact ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("• $contact", color = palette.primaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily)
                        Text(
                            text = "[REMOVE]",
                            color = palette.secondaryText,
                            fontSize = 10.sp,
                            fontFamily = fontProfile.fontFamily,
                            modifier = Modifier.clickable { onRemovePriorityContact(contact) }
                        )
                    }
                }
            }

            RetroActionButton(
                label = "3. URGENT 3X REPEAT BREAKTHROUGH: " + if (settings.dndRepeatThreeEnabled) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                inverted = settings.dndRepeatThreeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleDndRepeatThree(!settings.dndRepeatThreeEnabled) }
        }

        // SECTION 5: HOME WIDGETS & APP LOCK
        SettingsSectionBox("HOME SECTIONS & APP LOCK", palette, fontProfile) {
            RetroActionButton(
                label = "TELEMETRY BOX (CLOCK/STEPS/BREAK): " + if (settings.showTelemetryRow) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleShowTelemetry(!settings.showTelemetryRow) }

            RetroActionButton(
                label = "AUDIO PLAYER BAR: " + if (settings.showMediaBar) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleShowMedia(!settings.showMediaBar) }

            RetroActionButton(
                label = "WIDGET DECK (OFF = 32 APPS): " + if (settings.showWidgetDeck) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleShowWidgetDeck(!settings.showWidgetDeck) }

            if (settings.showWidgetDeck) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroActionButton("EVENTS: " + if (settings.showCalendarTab) "ON" else "OFF", palette, Modifier.weight(1f), fontProfile, inverted = settings.showCalendarTab) { onToggleShowCalendarTab(!settings.showCalendarTab) }
                    RetroActionButton("HABITS: " + if (settings.showHabitsTab) "ON" else "OFF", palette, Modifier.weight(1f), fontProfile, inverted = settings.showHabitsTab) { onToggleShowHabitsTab(!settings.showHabitsTab) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroActionButton("TO-DO: " + if (settings.showTodoTab) "ON" else "OFF", palette, Modifier.weight(1f), fontProfile, inverted = settings.showTodoTab) { onToggleShowTodoTab(!settings.showTodoTab) }
                    RetroActionButton("NOTES: " + if (settings.showNotesTab) "ON" else "OFF", palette, Modifier.weight(1f), fontProfile, inverted = settings.showNotesTab) { onToggleShowNotesTab(!settings.showNotesTab) }
                }
            }

            RetroActionButton(
                label = "MATH CHALLENGE (NON-ESSENTIAL): " + if (settings.requireCodeNonEssential) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleCodeNonEssential(!settings.requireCodeNonEssential) }

            RetroActionButton(
                label = "MATH CHALLENGE (ESSENTIAL APPS): " + if (settings.requireCodeEssential) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { onToggleCodeEssential(!settings.requireCodeEssential) }
        }

        // SECTION 6: WEATHER, WORLD CLOCKS & PERMISSIONS
        SettingsSectionBox("WEATHER, WORLD CLOCKS & PERMISSIONS", palette, fontProfile) {
            Text("Primary City: " + (settings.savedCity?.displayLabel() ?: "None"), color = palette.primaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily)
            Text("Extra Zones (max 2): " + (settings.extraZones.joinToString { it.name }.ifEmpty { "None" }), color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroActionButton("PRIMARY CITY", palette, Modifier.weight(1f), fontProfile, inverted = !addingExtraZone) { addingExtraZone = false }
                RetroActionButton("+WORLD CLOCK", palette, Modifier.weight(1f), fontProfile, inverted = addingExtraZone) { addingExtraZone = true }
            }
            if (settings.extraZones.isNotEmpty()) {
                RetroActionButton("CLEAR WORLD CLOCKS", palette, Modifier.fillMaxWidth(), fontProfile, onClick = onClearExtraZones)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = { cityQuery = it },
                    placeholder = { Text("Search city...", color = palette.secondaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.primaryText,
                        unfocusedTextColor = palette.primaryText,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border
                    ),
                    modifier = Modifier.weight(1f)
                )
                RetroActionButton(if (searching) "..." else "FIND", palette, fontProfile = fontProfile) {
                    scope.launch {
                        searching = true
                        searchResults = OpenMeteoClient.searchCity(cityQuery)
                        searching = false
                    }
                }
            }
            searchResults.forEach { city ->
                RetroActionButton(city.displayLabel(), palette, Modifier.fillMaxWidth(), fontProfile) {
                    if (addingExtraZone) onAddExtraZone(city) else onCitySelected(city)
                    searchResults = emptyList()
                    cityQuery = ""
                }
            }

            HorizontalDivider(color = palette.border)
            RetroActionButton("CALENDAR ACCESS: " + if (hasCalendarPermission) "GRANTED" else "TAP TO GRANT", palette, Modifier.fillMaxWidth(), fontProfile, onClick = onRequestCalendarPermission)
            RetroActionButton("STEPS SENSOR: " + if (hasStepPermission) "GRANTED" else "TAP TO GRANT", palette, Modifier.fillMaxWidth(), fontProfile, onClick = onRequestStepPermission)
            RetroActionButton("USAGE ACCESS (TIMERS): " + if (hasUsagePermission) "GRANTED" else "OPEN SETTINGS", palette, Modifier.fillMaxWidth(), fontProfile, onClick = onOpenUsageSettings)
            RetroActionButton("DISPLAY OVER APPS: " + if (hasOverlayPermission) "GRANTED" else "OPEN SETTINGS", palette, Modifier.fillMaxWidth(), fontProfile, onClick = onOpenOverlaySettings)
            RetroActionButton("CHANGE DEFAULT HOME APP", palette, Modifier.fillMaxWidth(), fontProfile, onClick = onOpenHomeSettings)
        }
    }
}

@Composable
private fun PerAppRuleDialog(
    app: InstalledApp,
    rule: AppRuleEntity,
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    fontScale: Float,
    onDismiss: () -> Unit,
    onSave: (AppRuleEntity) -> Unit
) {
    var draft by remember(rule) { mutableStateOf(rule) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.94f))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(palette.surface)
                .border(1.dp, palette.border)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = app.label.uppercase(),
                color = palette.primaryText,
                fontSize = FontProfiles.scaledSp(15f, fontScale),
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )

            RetroActionButton(
                label = if (draft.isEssential) "ESSENTIAL: YES (REMOVE)" else "ESSENTIAL: NO (PIN TO HOME)",
                palette = palette,
                fontProfile = fontProfile,
                inverted = draft.isEssential,
                modifier = Modifier.fillMaxWidth()
            ) { draft = draft.copy(isEssential = !draft.isEssential) }

            if (draft.isEssential) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroActionButton("MOVE UP (-1)", palette, Modifier.weight(1f), fontProfile) {
                        draft = draft.copy(essentialOrder = (draft.essentialOrder - 1).coerceAtLeast(0))
                    }
                    RetroActionButton("MOVE DOWN (+1)", palette, Modifier.weight(1f), fontProfile) {
                        draft = draft.copy(essentialOrder = draft.essentialOrder + 1)
                    }
                }
            }

            RetroActionButton(
                label = if (draft.isHidden) "HIDDEN: YES (UNHIDE)" else "HIDDEN: NO (HIDE APP)",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { draft = draft.copy(isHidden = !draft.isHidden) }

            val codeLabel = when (draft.requireCodeOverride) {
                null -> "MATH CHALLENGE: FOLLOW GLOBAL"
                true -> "MATH CHALLENGE: ALWAYS ON"
                false -> "MATH CHALLENGE: ALWAYS OFF"
            }
            RetroActionButton(codeLabel, palette, Modifier.fillMaxWidth(), fontProfile) {
                val next = when (draft.requireCodeOverride) {
                    null -> true
                    true -> false
                    false -> null
                }
                draft = draft.copy(requireCodeOverride = next)
            }

            RetroActionButton(
                label = "ASK SESSION LIMIT ON OPEN: " + if (draft.askSessionLimitOnOpen) "ON" else "OFF",
                palette = palette,
                fontProfile = fontProfile,
                modifier = Modifier.fillMaxWidth()
            ) { draft = draft.copy(askSessionLimitOnOpen = !draft.askSessionLimitOnOpen) }

            Text("PIXEL ICON:", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PixelIconLibrary.iconKeys.forEach { key ->
                    val selected = (draft.pixelIconKey ?: PixelIconLibrary.autoDetectIconKey(app.packageName, app.label)) == key
                    Box(
                        modifier = Modifier
                            .background(if (selected) palette.primaryText else palette.background)
                            .border(1.dp, palette.border)
                            .clickable { draft = draft.copy(pixelIconKey = key) }
                            .padding(8.dp)
                    ) {
                        PixelIconCanvas(
                            iconKey = key,
                            tint = if (selected) palette.background else palette.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = "DAILY TIME LIMIT: " + (draft.dailyLimitMinutes?.let { "${it}M" } ?: "UNLIMITED"),
                color = palette.secondaryText,
                fontSize = 10.sp,
                fontFamily = fontProfile.fontFamily
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(null, 15, 30, 60, 90).forEach { mins ->
                    val active = draft.dailyLimitMinutes == mins
                    RetroActionButton(
                        label = mins?.let { "${it}M" } ?: "OFF",
                        palette = palette,
                        fontProfile = fontProfile,
                        inverted = active
                    ) {
                        draft = draft.copy(dailyLimitMinutes = mins)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroActionButton("CANCEL", palette, Modifier.weight(1f), fontProfile, onClick = onDismiss)
                RetroActionButton("SAVE", palette, Modifier.weight(1f), fontProfile, inverted = true) { onSave(draft) }
            }
        }
    }
}

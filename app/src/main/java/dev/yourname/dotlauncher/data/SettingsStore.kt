package dev.yourname.dotlauncher.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dev.yourname.dotlauncher.ui.settings.CachedWeather
import dev.yourname.dotlauncher.ui.settings.SavedCity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dotLauncherPrefs by preferencesDataStore(name = "dotlauncher_settings")

data class DailyHabit(
    val id: Int,
    val title: String,
    val completedDate: String = ""
) {
    fun isDoneToday(today: String = LocalDate.now().toString()): Boolean = completedDate == today
}

data class TodoItem(
    val id: Long,
    val text: String,
    val isDone: Boolean = false
)

data class LauncherSettings(
    val themeMode: String = "DARK", // "LIGHT", "AUTO", "DARK"
    val themeId: String = "amoled_black",
    val fontId: String = "ndot_57",
    val fontScale: Float = 1.0f,
    val hideNotificationBar: Boolean = false,
    val followSun: Boolean = false,
    val lcdTint: Float = 0.0f,
    val lcdContrast: Float = 1.0f,
    val requireCodeNonEssential: Boolean = true,
    val requireCodeEssential: Boolean = false,
    val showTelemetryRow: Boolean = true,
    val showMediaBar: Boolean = false,
    val showWidgetDeck: Boolean = true,
    val showCalendarTab: Boolean = true,
    val showHabitsTab: Boolean = true,
    val showTodoTab: Boolean = true,
    val showNotesTab: Boolean = true,
    val activeWidgetTab: String = "HABITS",
    // Built-in Tools & Games pinned to bottom bar ("converter", "currency", "calculator", "timer", "snake", "bricks", "pairs", "mines")
    val pinnedMiniApps: Set<String> = emptySet(),
    // DND & Notification Gatekeeper
    val dndEnabled: Boolean = false,
    val dndMode: String = "MUTE", // "MUTE", "PRIORITY", "NONE"
    val dndDelayEnabled: Boolean = false,
    val dndDelayMinutes: Int = 15, // 15, 30, 45, 60
    val dndPriorityEnabled: Boolean = false,
    val dndPriorityContacts: List<String> = emptyList(),
    val dndRepeatThreeEnabled: Boolean = true,
    val savedCity: SavedCity? = null,
    val cachedWeather: CachedWeather? = null,
    val extraZones: List<SavedCity> = emptyList(),
    val habits: List<DailyHabit> = listOf(
        DailyHabit(1, "Walk for 30 minutes"),
        DailyHabit(2, "Text someone you love"),
        DailyHabit(3, "Ten minutes outside")
    ),
    val todos: List<TodoItem> = listOf(
        TodoItem(1L, "Tap + ADD to create a task", false)
    ),
    val scratchpadNote: String = ""
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val FONT_ID = stringPreferencesKey("font_id")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIDE_NOTIF_BAR = booleanPreferencesKey("hide_notif_bar")
        val FOLLOW_SUN = booleanPreferencesKey("follow_sun")
        val LCD_TINT = floatPreferencesKey("lcd_tint")
        val LCD_CONTRAST = floatPreferencesKey("lcd_contrast")
        val CODE_NON_ESSENTIAL = booleanPreferencesKey("code_non_essential")
        val CODE_ESSENTIAL = booleanPreferencesKey("code_essential")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry")
        val SHOW_MEDIA = booleanPreferencesKey("show_media")
        val SHOW_WIDGET_DECK = booleanPreferencesKey("show_widget_deck")
        val SHOW_CALENDAR_TAB = booleanPreferencesKey("show_calendar_tab")
        val SHOW_HABITS_TAB = booleanPreferencesKey("show_habits_tab")
        val SHOW_TODO_TAB = booleanPreferencesKey("show_todo_tab")
        val SHOW_NOTES_TAB = booleanPreferencesKey("show_notes_tab")
        val ACTIVE_WIDGET_TAB = stringPreferencesKey("active_widget_tab")
        val PINNED_MINI_APPS = stringSetPreferencesKey("pinned_mini_apps")
        val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
        val DND_MODE = stringPreferencesKey("dnd_mode")
        val DND_DELAY_ENABLED = booleanPreferencesKey("dnd_delay_enabled")
        val DND_DELAY_MINUTES = intPreferencesKey("dnd_delay_minutes")
        val DND_PRIORITY_ENABLED = booleanPreferencesKey("dnd_priority_enabled")
        val DND_PRIORITY_CONTACTS = stringPreferencesKey("dnd_priority_contacts")
        val DND_REPEAT_THREE = booleanPreferencesKey("dnd_repeat_three")
        val SAVED_CITY_JSON = stringPreferencesKey("saved_city_json")
        val CACHED_WEATHER_JSON = stringPreferencesKey("cached_weather_json")
        val EXTRA_ZONES_JSON = stringPreferencesKey("extra_zones_json")
        val HABITS_JSON = stringPreferencesKey("habits_json")
        val TODOS_JSON = stringPreferencesKey("todos_json")
        val SCRATCHPAD_NOTE = stringPreferencesKey("scratchpad_note")
    }

    val settingsFlow: Flow<LauncherSettings> = context.dotLauncherPrefs.data.map { prefs ->
        LauncherSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "DARK",
            themeId = prefs[Keys.THEME_ID] ?: "amoled_black",
            fontId = prefs[Keys.FONT_ID] ?: "ndot_57",
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            hideNotificationBar = prefs[Keys.HIDE_NOTIF_BAR] ?: false,
            followSun = prefs[Keys.FOLLOW_SUN] ?: false,
            lcdTint = prefs[Keys.LCD_TINT] ?: 0.0f,
            lcdContrast = prefs[Keys.LCD_CONTRAST] ?: 1.0f,
            requireCodeNonEssential = prefs[Keys.CODE_NON_ESSENTIAL] ?: true,
            requireCodeEssential = prefs[Keys.CODE_ESSENTIAL] ?: false,
            showTelemetryRow = prefs[Keys.SHOW_TELEMETRY] ?: true,
            showMediaBar = prefs[Keys.SHOW_MEDIA] ?: false,
            showWidgetDeck = prefs[Keys.SHOW_WIDGET_DECK] ?: true,
            showCalendarTab = prefs[Keys.SHOW_CALENDAR_TAB] ?: true,
            showHabitsTab = prefs[Keys.SHOW_HABITS_TAB] ?: true,
            showTodoTab = prefs[Keys.SHOW_TODO_TAB] ?: true,
            showNotesTab = prefs[Keys.SHOW_NOTES_TAB] ?: true,
            activeWidgetTab = prefs[Keys.ACTIVE_WIDGET_TAB] ?: "HABITS",
            pinnedMiniApps = prefs[Keys.PINNED_MINI_APPS] ?: emptySet(),
            dndEnabled = prefs[Keys.DND_ENABLED] ?: false,
            dndMode = prefs[Keys.DND_MODE] ?: "MUTE",
            dndDelayEnabled = prefs[Keys.DND_DELAY_ENABLED] ?: false,
            dndDelayMinutes = prefs[Keys.DND_DELAY_MINUTES] ?: 15,
            dndPriorityEnabled = prefs[Keys.DND_PRIORITY_ENABLED] ?: false,
            dndPriorityContacts = prefs[Keys.DND_PRIORITY_CONTACTS]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList(),
            dndRepeatThreeEnabled = prefs[Keys.DND_REPEAT_THREE] ?: true,
            savedCity = prefs[Keys.SAVED_CITY_JSON]?.let(::parseCity),
            cachedWeather = prefs[Keys.CACHED_WEATHER_JSON]?.let(::parseWeather),
            extraZones = prefs[Keys.EXTRA_ZONES_JSON]?.let(::parseCityList) ?: emptyList(),
            habits = prefs[Keys.HABITS_JSON]?.let(::parseHabits) ?: LauncherSettings().habits,
            todos = prefs[Keys.TODOS_JSON]?.let(::parseTodos) ?: LauncherSettings().todos,
            scratchpadNote = prefs[Keys.SCRATCHPAD_NOTE] ?: ""
        )
    }

    suspend fun setThemeMode(mode: String) = update {
        it[Keys.THEME_MODE] = mode
        it[Keys.FOLLOW_SUN] = (mode == "AUTO")
        if (mode == "LIGHT") it[Keys.THEME_ID] = "light_lcd"
        if (mode == "DARK") it[Keys.THEME_ID] = "amoled_black"
    }
    suspend fun setTheme(id: String) = update { it[Keys.THEME_ID] = id }
    suspend fun setFont(id: String) = update { it[Keys.FONT_ID] = id }
    suspend fun setFontScale(scale: Float) = update { it[Keys.FONT_SCALE] = scale.coerceIn(0.8f, 1.35f) }
    suspend fun setHideNotificationBar(hide: Boolean) = update { it[Keys.HIDE_NOTIF_BAR] = hide }
    suspend fun setFollowSun(enabled: Boolean) = update { it[Keys.FOLLOW_SUN] = enabled }
    suspend fun setLcdTint(v: Float) = update { it[Keys.LCD_TINT] = v }
    suspend fun setLcdContrast(v: Float) = update { it[Keys.LCD_CONTRAST] = v }
    suspend fun setCodeNonEssential(enabled: Boolean) = update { it[Keys.CODE_NON_ESSENTIAL] = enabled }
    suspend fun setCodeEssential(enabled: Boolean) = update { it[Keys.CODE_ESSENTIAL] = enabled }

    suspend fun togglePinnedMiniApp(key: String) = update { prefs ->
        val current = prefs[Keys.PINNED_MINI_APPS] ?: emptySet()
        prefs[Keys.PINNED_MINI_APPS] = if (key in current) current - key else current + key
    }

    suspend fun setDndEnabled(enabled: Boolean) = update { it[Keys.DND_ENABLED] = enabled }
    suspend fun setDndMode(mode: String) = update { it[Keys.DND_MODE] = mode }
    suspend fun setDndDelayEnabled(enabled: Boolean) = update { it[Keys.DND_DELAY_ENABLED] = enabled }
    suspend fun setDndDelayMinutes(mins: Int) = update { it[Keys.DND_DELAY_MINUTES] = mins }
    suspend fun setDndPriorityEnabled(enabled: Boolean) = update { it[Keys.DND_PRIORITY_ENABLED] = enabled }
    suspend fun setDndRepeatThreeEnabled(enabled: Boolean) = update { it[Keys.DND_REPEAT_THREE] = enabled }
    suspend fun addPriorityContact(name: String) = update { prefs ->
        val existing = prefs[Keys.DND_PRIORITY_CONTACTS]?.split("|")?.filter { it.isNotBlank() }.orEmpty()
        val clean = name.trim()
        if (clean.isNotEmpty() && clean !in existing) {
            prefs[Keys.DND_PRIORITY_CONTACTS] = (existing + clean).joinToString("|")
        }
    }
    suspend fun removePriorityContact(name: String) = update { prefs ->
        val existing = prefs[Keys.DND_PRIORITY_CONTACTS]?.split("|")?.filter { it.isNotBlank() }.orEmpty()
        prefs[Keys.DND_PRIORITY_CONTACTS] = existing.filterNot { it == name }.joinToString("|")
    }

    suspend fun setShowTelemetry(enabled: Boolean) = update { it[Keys.SHOW_TELEMETRY] = enabled }
    suspend fun setShowMedia(enabled: Boolean) = update { it[Keys.SHOW_MEDIA] = enabled }
    suspend fun setShowWidgetDeck(enabled: Boolean) = update { it[Keys.SHOW_WIDGET_DECK] = enabled }
    suspend fun setShowCalendarTab(enabled: Boolean) = update { it[Keys.SHOW_CALENDAR_TAB] = enabled }
    suspend fun setShowHabitsTab(enabled: Boolean) = update { it[Keys.SHOW_HABITS_TAB] = enabled }
    suspend fun setShowTodoTab(enabled: Boolean) = update { it[Keys.SHOW_TODO_TAB] = enabled }
    suspend fun setShowNotesTab(enabled: Boolean) = update { it[Keys.SHOW_NOTES_TAB] = enabled }
    suspend fun setActiveWidgetTab(tab: String) = update { it[Keys.ACTIVE_WIDGET_TAB] = tab }

    suspend fun saveCity(city: SavedCity) = update {
        it[Keys.SAVED_CITY_JSON] = cityToJson(city).toString()
    }

    suspend fun addExtraZone(city: SavedCity) = update { prefs ->
        val existing = prefs[Keys.EXTRA_ZONES_JSON]?.let(::parseCityList).orEmpty()
        val updated = (existing.filterNot { it.name == city.name } + city).takeLast(2)
        val arr = JSONArray()
        updated.forEach { arr.put(cityToJson(it)) }
        prefs[Keys.EXTRA_ZONES_JSON] = arr.toString()
    }

    suspend fun clearExtraZones() = update { it.remove(Keys.EXTRA_ZONES_JSON) }

    suspend fun saveHabits(habits: List<DailyHabit>) = update { prefs ->
        val arr = JSONArray()
        habits.forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("completedDate", h.completedDate)
            })
        }
        prefs[Keys.HABITS_JSON] = arr.toString()
    }

    suspend fun saveTodos(todos: List<TodoItem>) = update { prefs ->
        val arr = JSONArray()
        todos.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("text", t.text)
                put("isDone", t.isDone)
            })
        }
        prefs[Keys.TODOS_JSON] = arr.toString()
    }

    suspend fun saveNote(text: String) = update {
        it[Keys.SCRATCHPAD_NOTE] = text
    }

    suspend fun saveWeather(weather: CachedWeather) = update {
        val json = JSONObject().apply {
            put("temp", weather.tempCelsius)
            put("code", weather.weatherCode)
            put("sunrise", weather.sunriseIso)
            put("sunset", weather.sunsetIso)
            put("updated", weather.updatedAtMillis)
        }.toString()
        it[Keys.CACHED_WEATHER_JSON] = json
    }

    private suspend fun update(block: (MutablePreferences) -> Unit) {
        context.dotLauncherPrefs.edit { block(it) }
    }

    private fun cityToJson(city: SavedCity) = JSONObject().apply {
        put("name", city.name)
        put("admin1", city.admin1)
        put("country", city.country)
        put("lat", city.latitude)
        put("lon", city.longitude)
        put("tz", city.timezone)
    }

    private fun parseCity(raw: String): SavedCity? = runCatching {
        val obj = JSONObject(raw)
        SavedCity(
            name = obj.getString("name"),
            admin1 = obj.optString("admin1", ""),
            country = obj.optString("country", ""),
            latitude = obj.getDouble("lat"),
            longitude = obj.getDouble("lon"),
            timezone = obj.optString("tz", "auto")
        )
    }.getOrNull()

    private fun parseCityList(raw: String): List<SavedCity> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                parseCity(arr.getJSONObject(i).toString())?.let(::add)
            }
        }
    }.getOrDefault(emptyList())

    private fun parseHabits(raw: String): List<DailyHabit> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    DailyHabit(
                        id = obj.getInt("id"),
                        title = obj.getString("title"),
                        completedDate = obj.optString("completedDate", "")
                    )
                )
            }
        }
    }.getOrDefault(LauncherSettings().habits)

    private fun parseTodos(raw: String): List<TodoItem> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    TodoItem(
                        id = obj.getLong("id"),
                        text = obj.getString("text"),
                        isDone = obj.optBoolean("isDone", false)
                    )
                )
            }
        }
    }.getOrDefault(LauncherSettings().todos)

    private fun parseWeather(raw: String): CachedWeather? = runCatching {
        val obj = JSONObject(raw)
        CachedWeather(
            tempCelsius = obj.getDouble("temp"),
            weatherCode = obj.getInt("code"),
            sunriseIso = obj.getString("sunrise"),
            sunsetIso = obj.getString("sunset"),
            updatedAtMillis = obj.getLong("updated")
        )
    }.getOrNull()
}

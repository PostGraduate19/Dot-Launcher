package dev.yourname.dotlauncher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val isEssential: Boolean = false,
    val essentialOrder: Int = 999,
    val isHidden: Boolean = false,
    val pixelIconKey: String? = null,
    // null = follow global setting; true/false = explicit per-app override
    val requireCodeOverride: Boolean? = null,
    // Daily cap in minutes (null = unlimited)
    val dailyLimitMinutes: Int? = null,
    // Prompt for current session timer before opening the app
    val askSessionLimitOnOpen: Boolean = true
)

@Entity(
    tableName = "daily_app_usage",
    primaryKeys = ["packageName", "dateKey"]
)
data class DailyAppUsageEntity(
    val packageName: String,
    val dateKey: String,
    val usedSeconds: Int = 0,
    val extensionsUsedToday: Int = 0,
    val extraSecondsGranted: Int = 0
) {
    companion object {
        const val MAX_DAILY_EXTENSIONS = 3
    }

    fun remainingExtensions(): Int = (MAX_DAILY_EXTENSIONS - extensionsUsedToday).coerceAtLeast(0)
}


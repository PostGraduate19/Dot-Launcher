package dev.yourname.dotlauncher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.time.LocalTime

@Immutable
data class LauncherPalette(
    val id: String,
    val label: String,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val accent: Color,
    val isColorMode: Boolean = false
) {
    fun withLcdAdjustments(tintAmount: Float, contrastAmount: Float): LauncherPalette {
        if (id == "amoled_black" && tintAmount <= 0.02f) {
            val cFactor = ((contrastAmount - 0.4f) / 1.0f).coerceIn(0f, 1f)
            return copy(
                primaryText = lerp(Color(0xFF888888), Color(0xFFFAFAFA), cFactor),
                secondaryText = lerp(Color(0xFF4A4A4A), Color(0xFF8E8E93), cFactor),
                border = lerp(Color(0xFF141414), Color(0xFF2C2C2E), cFactor)
            )
        }
        val greenWash = Color(0xFF9EB384)
        val t = tintAmount.coerceIn(0f, 0.45f)
        val c = ((contrastAmount - 0.5f) / 0.8f).coerceIn(0f, 1f)

        val tintedBg = lerp(background, greenWash, t)
        val tintedSurface = lerp(surface, greenWash, t * 0.85f)
        val tintedElevated = lerp(surfaceElevated, greenWash, t * 0.75f)
        val adjustedPrimary = lerp(lerp(tintedBg, primaryText, 0.55f), primaryText, c)
        val adjustedSecondary = lerp(lerp(tintedBg, secondaryText, 0.5f), secondaryText, c)
        val adjustedBorder = lerp(lerp(tintedBg, border, 0.5f), border, c)

        return copy(
            background = tintedBg,
            surface = tintedSurface,
            surfaceElevated = tintedElevated,
            primaryText = adjustedPrimary,
            secondaryText = adjustedSecondary,
            border = adjustedBorder
        )
    }
}

object RetroThemes {
    val PitchBlackAmoled = LauncherPalette(
        id = "amoled_black",
        label = "Pitch Black AMOLED",
        background = Color(0xFF000000),
        surface = Color(0xFF09090B),
        surfaceElevated = Color(0xFF121215),
        primaryText = Color(0xFFF4F4F5),
        secondaryText = Color(0xFF71717A),
        border = Color(0xFF27272A),
        accent = Color(0xFFFFFFFF)
    )

    val LightLcd = LauncherPalette(
        id = "light_lcd",
        label = "Two-Tone Light LCD",
        background = Color(0xFFD5DDD0),
        surface = Color(0xFFC7D0C1),
        surfaceElevated = Color(0xFFBAC4B4),
        primaryText = Color(0xFF141912),
        secondaryText = Color(0xFF465242),
        border = Color(0xFF2D3629),
        accent = Color(0xFF141912)
    )

    val DarkLcd = LauncherPalette(
        id = "dark_lcd",
        label = "Two-Tone Dark LCD",
        background = Color(0xFF151914),
        surface = Color(0xFF1E241D),
        surfaceElevated = Color(0xFF272F26),
        primaryText = Color(0xFFD2DDD0),
        secondaryText = Color(0xFF839280),
        border = Color(0xFF3A4638),
        accent = Color(0xFFE4EFE2)
    )

    val PeaGreenLcd = LauncherPalette(
        id = "classic_lcd",
        label = "90s Pea-Green LCD",
        background = Color(0xFFC2CEB5),
        surface = Color(0xFFB4C1A6),
        surfaceElevated = Color(0xFFA7B598),
        primaryText = Color(0xFF182014),
        secondaryText = Color(0xFF3E4B37),
        border = Color(0xFF2A3524),
        accent = Color(0xFF182014)
    )

    val AmberTheme = LauncherPalette(
        id = "amber_terminal",
        label = "Amber Retro",
        background = Color(0xFF120B00),
        surface = Color(0xFF1E1300),
        surfaceElevated = Color(0xFF2B1B00),
        primaryText = Color(0xFFFFB000),
        secondaryText = Color(0xFFB37B00),
        border = Color(0xFF593D00),
        accent = Color(0xFFFFCC4D)
    )

    val BacklightTheme = LauncherPalette(
        id = "backlight_watch",
        label = "Watch Backlight",
        background = Color(0xFF052022),
        surface = Color(0xFF0A2E31),
        surfaceElevated = Color(0xFF103E42),
        primaryText = Color(0xFF5EF2E8),
        secondaryText = Color(0xFF33A39C),
        border = Color(0xFF195E63),
        accent = Color(0xFF9EFFF8)
    )

    val IceTheme = LauncherPalette(
        id = "ice_lcd",
        label = "Ice Blue-White",
        background = Color(0xFFE4EEF5),
        surface = Color(0xFFD3E2ED),
        surfaceElevated = Color(0xFFC2D6E5),
        primaryText = Color(0xFF0E2436),
        secondaryText = Color(0xFF44627A),
        border = Color(0xFF7B9BB5),
        accent = Color(0xFF0E2436)
    )

    val PaperTheme = LauncherPalette(
        id = "paper_light",
        label = "Paper E-Ink",
        background = Color(0xFFF7F7F4),
        surface = Color(0xFFECECE8),
        surfaceElevated = Color(0xFFE1E1DC),
        primaryText = Color(0xFF111111),
        secondaryText = Color(0xFF555555),
        border = Color(0xFFCCCCCC),
        accent = Color(0xFF111111)
    )

    val TerminalTheme = LauncherPalette(
        id = "terminal_green",
        label = "Phosphor Terminal",
        background = Color(0xFF020802),
        surface = Color(0xFF071407),
        surfaceElevated = Color(0xFF0C210C),
        primaryText = Color(0xFF39FF14),
        secondaryText = Color(0xFF1F9E0A),
        border = Color(0xFF135907),
        accent = Color(0xFF7CFF63)
    )

    val ColorModeTheme = LauncherPalette(
        id = "color_mode",
        label = "Color Mode (Full Icons)",
        background = Color(0xFF0D1015),
        surface = Color(0xFF161B24),
        surfaceElevated = Color(0xFF1F2633),
        primaryText = Color(0xFFF5F7FA),
        secondaryText = Color(0xFF94A3B8),
        border = Color(0xFF2D3748),
        accent = Color(0xFF38BDF8),
        isColorMode = true
    )

    val all = listOf(
        PitchBlackAmoled,
        LightLcd,
        DarkLcd,
        PeaGreenLcd,
        AmberTheme,
        BacklightTheme,
        IceTheme,
        PaperTheme,
        TerminalTheme,
        ColorModeTheme
    )

    fun resolve(
        themeId: String,
        followSun: Boolean,
        sunriseIso: String?,
        sunsetIso: String?,
        tintAmount: Float,
        contrastAmount: Float
    ): LauncherPalette {
        val effectiveId = if (followSun) {
            val isDaytime = checkIsDaytime(sunriseIso, sunsetIso)
            if (isDaytime) "light_lcd" else themeId.takeIf { it != "light_lcd" && it != "paper_light" && it != "ice_lcd" } ?: "amoled_black"
        } else {
            themeId
        }
        val base = all.firstOrNull { it.id == effectiveId } ?: PitchBlackAmoled
        return base.withLcdAdjustments(tintAmount, contrastAmount)
    }

    private fun checkIsDaytime(sunriseIso: String?, sunsetIso: String?): Boolean {
        val now = LocalTime.now()
        val sunrise = runCatching { LocalTime.parse(sunriseIso?.substringAfter("T")) }.getOrNull() ?: LocalTime.of(6, 30)
        val sunset = runCatching { LocalTime.parse(sunsetIso?.substringAfter("T")) }.getOrNull() ?: LocalTime.of(18, 30)
        return now.isAfter(sunrise) && now.isBefore(sunset)
    }
}


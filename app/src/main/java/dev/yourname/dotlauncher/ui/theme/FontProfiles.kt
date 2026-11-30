package dev.yourname.dotlauncher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.yourname.dotlauncher.R

@Immutable
data class LauncherFontProfile(
    val id: String,
    val label: String,
    val fontFamily: FontFamily,
    val headlineFamily: FontFamily,
    val letterSpacingMultiplier: Float,
    val clockWeight: FontWeight,
    val baseClockSizeSp: Float
)

object FontProfiles {

    private val Ndot55Family = FontFamily(
        Font(R.font.ndot_55, FontWeight.Normal),
        Font(R.font.ndot_55, FontWeight.Bold)
    )

    private val Ndot57Family = FontFamily(
        Font(R.font.ndot_57, FontWeight.Normal),
        Font(R.font.ndot_57, FontWeight.Bold)
    )

    private val LcdSolidFamily = FontFamily(
        Font(R.font.lcd_solid, FontWeight.Normal),
        Font(R.font.lcd_solid, FontWeight.Bold)
    )

    private val LcdClassicFamily = FontFamily(
        Font(R.font.lcd, FontWeight.Normal),
        Font(R.font.lcd, FontWeight.Bold)
    )

    private val GoogleSansFamily = FontFamily(
        Font(R.font.google_sans, FontWeight.Normal),
        Font(R.font.google_sans, FontWeight.Medium),
        Font(R.font.google_sans, FontWeight.Bold)
    )

    private val SfDisplayFamily = FontFamily(
        Font(R.font.sf_display_regular, FontWeight.Normal),
        Font(R.font.sf_display_regular, FontWeight.Medium),
        Font(R.font.sf_display_bold, FontWeight.SemiBold),
        Font(R.font.sf_display_bold, FontWeight.Bold)
    )

    val Ndot55 = LauncherFontProfile(
        id = "ndot_55",
        label = "Ndot 55 (5x5 Grid)",
        fontFamily = Ndot55Family,
        headlineFamily = Ndot55Family,
        letterSpacingMultiplier = 1.0f,
        clockWeight = FontWeight.Bold,
        baseClockSizeSp = 36f
    )

    val Ndot57 = LauncherFontProfile(
        id = "ndot_57",
        label = "Ndot 57 (5x7 Tall)",
        fontFamily = Ndot57Family,
        headlineFamily = Ndot57Family,
        letterSpacingMultiplier = 0.8f,
        clockWeight = FontWeight.Bold,
        baseClockSizeSp = 38f
    )

    val LcdSolid = LauncherFontProfile(
        id = "lcd_solid",
        label = "LCD Solid 1.12",
        fontFamily = LcdSolidFamily,
        headlineFamily = LcdSolidFamily,
        letterSpacingMultiplier = 0.9f,
        clockWeight = FontWeight.Bold,
        baseClockSizeSp = 36f
    )

    val LcdClassic = LauncherFontProfile(
        id = "lcd_classic",
        label = "LCD Classic",
        fontFamily = LcdClassicFamily,
        headlineFamily = LcdClassicFamily,
        letterSpacingMultiplier = 0.9f,
        clockWeight = FontWeight.Bold,
        baseClockSizeSp = 36f
    )

    val GoogleSans = LauncherFontProfile(
        id = "google_sans",
        label = "Google Sans",
        fontFamily = GoogleSansFamily,
        headlineFamily = GoogleSansFamily,
        letterSpacingMultiplier = 0.1f,
        clockWeight = FontWeight.Bold,
        baseClockSizeSp = 40f
    )

    val SfDisplay = LauncherFontProfile(
        id = "sf_display",
        label = "SF Display",
        fontFamily = SfDisplayFamily,
        headlineFamily = SfDisplayFamily,
        letterSpacingMultiplier = -0.2f,
        clockWeight = FontWeight.Bold,
        baseClockSizeSp = 40f
    )

    val all = listOf(Ndot57, Ndot55, LcdSolid, LcdClassic, GoogleSans, SfDisplay)

    // Backwards-compatible alias for ConsciousLaunchGate default parameters
    val DotMatrix: LauncherFontProfile = Ndot57

    fun byId(id: String): LauncherFontProfile = all.firstOrNull { it.id == id } ?: Ndot57

    fun spSpacing(baseSp: Float, profile: LauncherFontProfile): TextUnit =
        (baseSp * profile.letterSpacingMultiplier).sp

    fun scaledSp(baseSp: Float, fontScale: Float): TextUnit =
        (baseSp * fontScale.coerceIn(0.8f, 1.35f)).sp
}

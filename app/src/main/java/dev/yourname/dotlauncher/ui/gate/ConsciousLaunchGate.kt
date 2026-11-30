package dev.yourname.dotlauncher.ui.gate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yourname.dotlauncher.ui.theme.FontProfiles
import dev.yourname.dotlauncher.ui.theme.LauncherFontProfile
import dev.yourname.dotlauncher.ui.theme.LauncherPalette
import dev.yourname.dotlauncher.ui.theme.PixelIconCanvas
import kotlin.random.Random

@Composable
fun ConsciousLaunchGate(
    appName: String,
    iconKey: String = "app",
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile = FontProfiles.DotMatrix,
    requireCode: Boolean,
    askSessionLimit: Boolean,
    dailyLimitMinutes: Int?,
    usedSecondsToday: Int,
    extraSecondsGranted: Int,
    extensionsUsedToday: Int,
    onCancel: () -> Unit,
    onLaunchApproved: (sessionMinutes: Int?, usedExtensionNow: Boolean) -> Unit
) {
    // Generate a 2-digit math problem whose answer is also a clean 2-digit number (10..99)
    val mathChallenge = remember(appName) {
        val isAddition = Random.nextBoolean()
        if (isAddition) {
            val a = Random.nextInt(12, 55)
            val b = Random.nextInt(11, 44)
            Triple("$a + $b", a + b, (a + b).toString())
        } else {
            val a = Random.nextInt(35, 98)
            val b = Random.nextInt(11, a - 10)
            Triple("$a - $b", a - b, (a - b).toString())
        }
    }

    var answerInput by remember { mutableStateOf("") }
    var wrongShake by remember { mutableStateOf(false) }

    val usedMinutes = usedSecondsToday / 60
    val totalAllowedSeconds = (dailyLimitMinutes ?: 0) * 60 + extraSecondsGranted
    val dailyLimitReached = dailyLimitMinutes != null && usedSecondsToday >= totalAllowedSeconds

    // Auto-approve immediately if neither math gate nor daily limit blocks opening
    LaunchedEffect(requireCode, dailyLimitReached) {
        if (!requireCode && !dailyLimitReached) {
            onLaunchApproved(null, false)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top-right "NOT NOW" text button
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = "NOT NOW",
                color = palette.secondaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.fontFamily,
                modifier = Modifier.clickable(onClick = onCancel).padding(4.dp)
            )
        }

        // Upper-Middle Boxless App Identity: Icon -> Name -> Minutes Used ("Xm")
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PixelIconCanvas(
                iconKey = iconKey,
                tint = palette.primaryText,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = appName.uppercase(),
                color = palette.primaryText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${usedMinutes}m",
                color = palette.secondaryText,
                fontSize = 13.sp,
                fontFamily = fontProfile.fontFamily
            )
        }

        // 2-Digit Math Problem + "__" Readout + Tactile Numberpad
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (dailyLimitReached) {
                Text(
                    text = "DAILY LIMIT REACHED (${dailyLimitMinutes}m)",
                    color = palette.primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontProfile.fontFamily
                )
            }

            Text(
                text = "${mathChallenge.first} =",
                color = palette.primaryText,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )

            // "__" Answer Slot
            val slotDisplay = when (answerInput.length) {
                0 -> "__"
                1 -> "${answerInput}_"
                else -> answerInput
            }
            Text(
                text = slotDisplay,
                color = if (wrongShake) palette.secondaryText else palette.primaryText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily,
                letterSpacing = 6.sp
            )

            Spacer(Modifier.height(4.dp))

            val padRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "DEL")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                padRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .background(palette.surface)
                                    .border(1.dp, palette.border)
                                    .clickable {
                                        wrongShake = false
                                        when (key) {
                                            "CLR" -> answerInput = ""
                                            "DEL" -> if (answerInput.isNotEmpty()) answerInput = answerInput.dropLast(1)
                                            else -> {
                                                if (answerInput.length < 2) {
                                                    val next = answerInput + key
                                                    answerInput = next
                                                    if (next.length == 2) {
                                                        if (next == mathChallenge.third) {
                                                            onLaunchApproved(if (dailyLimitReached) 5 else null, dailyLimitReached)
                                                        } else {
                                                            wrongShake = true
                                                            answerInput = ""
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    color = palette.primaryText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontProfile.fontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RetroActionButton(
    label: String,
    palette: LauncherPalette,
    modifier: Modifier = Modifier,
    fontProfile: LauncherFontProfile = FontProfiles.DotMatrix,
    inverted: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor = if (inverted) palette.primaryText else palette.surface
    val fgColor = if (inverted) palette.background else palette.primaryText

    Box(
        modifier = modifier
            .background(bgColor)
            .border(1.dp, palette.border)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fgColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontProfile.fontFamily,
            letterSpacing = FontProfiles.spSpacing(0.8f, fontProfile)
        )
    }
}

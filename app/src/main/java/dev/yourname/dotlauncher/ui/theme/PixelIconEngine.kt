package dev.yourname.dotlauncher.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

object PixelIconLibrary {

    val icons: Map<String, List<String>> = mapOf(
        "phone" to listOf(
            "..XXXX......",
            ".XXXXXX.....",
            ".XXX........",
            ".XXX........",
            "..XXX.......",
            "...XXX......",
            "....XXX.....",
            ".....XXX....",
            "......XXX...",
            ".......XXX..",
            ".....XXXXXX.",
            "......XXXX.."
        ),
        "messages" to listOf(
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "XX..XXXX..XX",
            "XXXXXXXXXXXX",
            "XX.XXXXXX.XX",
            "XXXXXXXXXXXX",
            "XXXXXXXXXXXX",
            ".XXXXXXXXXX.",
            "..XXX.......",
            ".XXX........",
            "XX..........",
            "............"
        ),
        "camera" to listOf(
            "....XXXX....",
            "...XXXXXX...",
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "XXXX....XXXX",
            "XXX..XX..XXX",
            "XXX..XX..XXX",
            "XXXX....XXXX",
            "XXXXXXXXXXXX",
            ".XXXXXXXXXX.",
            "............",
            "............"
        ),
        "maps" to listOf(
            "....XXXX....",
            "...XXXXXX...",
            "..XXX..XXX..",
            "..XX....XX..",
            "..XXX..XXX..",
            "...XXXXXX...",
            "....XXXX....",
            ".....XX.....",
            "..XXXXXXXX..",
            ".XX..XX..XX.",
            "XXXXXXXXXXXX",
            "............"
        ),
        "bank" to listOf(
            ".....XX.....",
            "...XXXXXX...",
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "..XX.XX.XX..",
            "..XX.XX.XX..",
            "..XX.XX.XX..",
            "..XX.XX.XX..",
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "............",
            "............"
        ),
        "mail" to listOf(
            "............",
            "XXXXXXXXXXXX",
            "XX..XXXX..XX",
            "XXX..XX..XXX",
            "XXXX....XXXX",
            "XX.XXXXXX.XX",
            "XX........XX",
            "XX........XX",
            "XXXXXXXXXXXX",
            "............",
            "............",
            "............"
        ),
        "music" to listOf(
            "....XXXXXXXX",
            "....XXXXXXXX",
            "....XX....XX",
            "....XX....XX",
            "....XX....XX",
            "....XX....XX",
            "..XXXX..XXXX",
            ".XXXXX.XXXXX",
            ".XXXXX.XXXXX",
            "..XXXX..XXXX",
            "............",
            "............"
        ),
        "clock" to listOf(
            "...XXXXXX...",
            "..XXXXXXXX..",
            ".XXX.XX.XXX.",
            "XXXX.XX.XXXX",
            "XXXX.XX.XXXX",
            "XXXX.XXXXXX.",
            "XXXX........",
            ".XXXXXXXXXX.",
            "..XXXXXXXX..",
            "...XXXXXX...",
            "............",
            "............"
        ),
        "calendar" to listOf(
            "..XX....XX..",
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "XX........XX",
            "XX.XX..XX.XX",
            "XX.XX..XX.XX",
            "XX........XX",
            "XX.XX..XX.XX",
            "XX.XX..XX.XX",
            "XXXXXXXXXXXX",
            "............",
            "............"
        ),
        "browser" to listOf(
            "...XXXXXX...",
            "..XX.XX.XX..",
            ".XX..XX..XX.",
            "XXXXXXXXXXXX",
            "XX...XX...XX",
            "XXXXXXXXXXXX",
            ".XX..XX..XX.",
            "..XX.XX.XX..",
            "...XXXXXX...",
            "............",
            "............",
            "............"
        ),
        "wallet" to listOf(
            ".XXXXXXXXXX.",
            "XXXXXXXXXXXX",
            "XX........XX",
            "XX.....XXXXX",
            "XX.....XX.XX",
            "XX.....XXXXX",
            "XX........XX",
            "XXXXXXXXXXXX",
            ".XXXXXXXXXX.",
            "............",
            "............",
            "............"
        ),
        "settings" to listOf(
            "....XXXX....",
            ".XX.XXXX.XX.",
            ".XXXXXXXXXX.",
            "..XXX..XXX..",
            "XXXX....XXXX",
            "XXXX....XXXX",
            "..XXX..XXX..",
            ".XXXXXXXXXX.",
            ".XX.XXXX.XX.",
            "....XXXX....",
            "............",
            "............"
        ),
        "heart" to listOf(
            ".XXX....XXX.",
            "XXXXX..XXXXX",
            "XXXXXXXXXXXX",
            "XXXXXXXXXXXX",
            ".XXXXXXXXXX.",
            "..XXXXXXXX..",
            "...XXXXXX...",
            "....XXXX....",
            ".....XX.....",
            "............",
            "............",
            "............"
        ),
        "star" to listOf(
            ".....XX.....",
            ".....XX.....",
            "....XXXX....",
            "XXXXXXXXXXXX",
            ".XXXXXXXXXX.",
            "..XXXXXXXX..",
            "..XXX..XXX..",
            ".XXX....XXX.",
            ".XX......XX.",
            "............",
            "............",
            "............"
        ),
        "pencil" to listOf(
            "........XXX.",
            ".......XXXX.",
            "......XXXX..",
            ".....XXXX...",
            "....XXXX....",
            "...XXXX.....",
            "..XXXX......",
            ".XXXX.......",
            ".XXX........",
            "XXXX........",
            "............",
            "............"
        ),
        "converter" to listOf(
            "..XX........",
            ".XXXX..XXXX.",
            "XXXXXX.XXXX.",
            "..XX........",
            "..XX........",
            "........XX..",
            ".XXXX.XXXXXX",
            ".XXXX..XXXX.",
            "........XX..",
            "............",
            "............",
            "............"
        ),
        "currency" to listOf(
            ".....XX.....",
            "..XXXXXXXX..",
            ".XX..XX..XX.",
            ".XX..XX.....",
            "..XXXXXXXX..",
            ".....XX..XX.",
            ".XX..XX..XX.",
            "..XXXXXXXX..",
            ".....XX.....",
            "............",
            "............",
            "............"
        ),
        "calculator" to listOf(
            ".XXXXXXXXXX.",
            ".XX......XX.",
            ".XX.XXXX.XX.",
            ".XX......XX.",
            ".XX.XX.XX.X.",
            ".XX......XX.",
            ".XX.XX.XX.X.",
            ".XX......XX.",
            ".XX.XX.XX.X.",
            ".XXXXXXXXXX.",
            "............",
            "............"
        ),
        "timer" to listOf(
            "...XXXXXX...",
            ".....XX.....",
            "..XXXXXXXX..",
            ".XX..XX..XX.",
            "XX...XX...XX",
            "XX...XXXX.XX",
            "XX........XX",
            ".XX......XX.",
            "..XXXXXXXX..",
            "............",
            "............",
            "............"
        ),
        "snake" to listOf(
            "..XXXXXXXX..",
            ".XX......XX.",
            ".XX.XXXX.XX.",
            "....XXXX....",
            "..XXXXXX....",
            ".XX.........",
            ".XX..XXXXXX.",
            "..XXXX...XX.",
            ".........XX.",
            "............",
            "............",
            "............"
        ),
        "bricks" to listOf(
            "XXXXX.XXXXXX",
            "XXXXX.XXXXXX",
            "............",
            "XXX.XXXXX.XX",
            "XXX.XXXXX.XX",
            "............",
            ".....XX.....",
            "....XXXX....",
            "..XXXXXXXX..",
            "............",
            "............",
            "............"
        ),
        "pairs" to listOf(
            ".XXXX..XXXX.",
            ".X..X..X..X.",
            ".X..X..X..X.",
            ".XXXX..XXXX.",
            "............",
            ".XXXX..XXXX.",
            ".X..X..X..X.",
            ".X..X..X..X.",
            ".XXXX..XXXX.",
            "............",
            "............",
            "............"
        ),
        "mines" to listOf(
            ".....XX.....",
            "..X..XX..X..",
            "...XXXXXX...",
            ".XXXXXXXXXX.",
            "XXXX.XX.XXXX",
            ".XXXXXXXXXX.",
            "...XXXXXX...",
            "..X..XX..X..",
            ".....XX.....",
            "............",
            "............",
            "............"
        ),
        "app" to listOf(
            ".XXXX..XXXX.",
            "XXXXX..XXXXX",
            "XXXXX..XXXXX",
            ".XXXX..XXXX.",
            "............",
            ".XXXX..XXXX.",
            "XXXXX..XXXXX",
            "XXXXX..XXXXX",
            ".XXXX..XXXX.",
            "............",
            "............",
            "............"
        )
    )

    val iconKeys = icons.keys.toList()

    fun autoDetectIconKey(packageName: String, label: String): String {
        val hay = "$packageName$label".lowercase()
        return when {
            "dialer" in hay || "phone" in hay || "contacts" in hay -> "phone"
            "mms" in hay || "message" in hay || "whatsapp" in hay || "telegram" in hay || "signal" in hay -> "messages"
            "camera" in hay || "photo" in hay || "gallery" in hay -> "camera"
            "map" in hay || "uber" in hay || "ola" in hay || "train" in hay -> "maps"
            "bank" in hay || "pay" in hay || "upi" in hay || "wallet" in hay || "finance" in hay -> "wallet"
            "mail" in hay || "gmail" in hay || "outlook" in hay -> "mail"
            "music" in hay || "spotify" in hay || "youtube" in hay || "audio" in hay -> "music"
            "clock" in hay || "alarm" in hay -> "clock"
            "calendar" in hay -> "calendar"
            "chrome" in hay || "browser" in hay || "firefox" in hay || "brave" in hay -> "browser"
            "settings" in hay -> "settings"
            "edit" in hay || "note" in hay || "pen" in hay -> "pencil"
            else -> "app"
        }
    }
}

@Composable
fun PixelIconCanvas(
    iconKey: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val grid = PixelIconLibrary.icons[iconKey] ?: PixelIconLibrary.icons["app"]!!
    Canvas(modifier = modifier) {
        val rows = grid.size
        val cols = grid.firstOrNull()?.length ?: 12
        val cellW = size.width / cols
        val cellH = size.height / rows
        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in rowStr.indices) {
                if (rowStr[c] == 'X') {
                    drawRect(
                        color = tint,
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(cellW * 0.94f, cellH * 0.94f)
                    )
                }
            }
        }
    }
}

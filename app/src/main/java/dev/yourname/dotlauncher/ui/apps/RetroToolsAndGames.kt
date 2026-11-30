package dev.yourname.dotlauncher.ui.apps

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yourname.dotlauncher.ui.gate.RetroActionButton
import dev.yourname.dotlauncher.ui.theme.LauncherFontProfile
import dev.yourname.dotlauncher.ui.theme.LauncherPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.random.Random

data class MiniAppMeta(
    val key: String,
    val title: String,
    val subtitle: String,
    val category: String // "TOOL" or "GAME"
)

object RetroMiniApps {
    val all = listOf(
        MiniAppMeta("converter", "CONVERTER", "Distance, weight, temp & volume", "TOOL"),
        MiniAppMeta("currency", "CURRENCY", "160+ currencies • daily offline cache", "TOOL"),
        MiniAppMeta("calculator", "CALCULATOR", "Big keys & last sum readout", "TOOL"),
        MiniAppMeta("timer", "TIMER", "Countdown & stopwatch on one screen", "TOOL"),
        MiniAppMeta("snake", "SNAKES", "Classic retro keypad snake", "GAME"),
        MiniAppMeta("bricks", "BRICKS", "10 walls of bricks on keypad", "GAME"),
        MiniAppMeta("pairs", "PAIRS", "20 cards • find the 10 pairs", "GAME"),
        MiniAppMeta("mines", "MINES", "Clear the board or hit a mine", "GAME")
    )
    val tools = all.filter { it.category == "TOOL" }
    val games = all.filter { it.category == "GAME" }
    fun byKey(key: String) = all.firstOrNull { it.key == key }
}

@Composable
fun MiniAppHostScreen(
    appKey: String,
    palette: LauncherPalette,
    fontProfile: LauncherFontProfile,
    onClose: () -> Unit
) {
    val meta = RetroMiniApps.byKey(appKey)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "< BACK",
                color = palette.primaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.fontFamily,
                modifier = Modifier.clickable(onClick = onClose).padding(vertical = 4.dp)
            )
            Text(
                text = meta?.title ?: appKey.uppercase(),
                color = palette.primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )
            Spacer(Modifier.width(44.dp))
        }
        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (appKey) {
                "converter" -> UnitConverterView(palette, fontProfile)
                "currency" -> CurrencyConverterView(palette, fontProfile)
                "calculator" -> RetroCalculatorView(palette, fontProfile)
                "timer" -> TimerAndStopwatchView(palette, fontProfile)
                "snake" -> SnakeGameView(palette, fontProfile)
                "bricks" -> BricksGameView(palette, fontProfile)
                "pairs" -> PairsGameView(palette, fontProfile)
                "mines" -> MinesGameView(palette, fontProfile)
            }
        }
    }
}

// ---------------------------------------------------------
// TOOL 1: UNIT CONVERTER
// ---------------------------------------------------------
@Composable
private fun UnitConverterView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    val categories = listOf("DISTANCE", "WEIGHT", "TEMP", "VOLUME")
    var cat by remember { mutableStateOf("DISTANCE") }
    var inputStr by remember { mutableStateOf("10") }
    var fromIdx by remember { mutableIntStateOf(0) }
    var toIdx by remember { mutableIntStateOf(1) }

    val units = when (cat) {
        "DISTANCE" -> listOf("KM", "MI", "M", "FT", "CM", "IN")
        "WEIGHT" -> listOf("KG", "LB", "G", "OZ")
        "TEMP" -> listOf("°C", "°F", "K")
        else -> listOf("L", "GAL", "ML", "FL OZ")
    }

    val num = inputStr.toDoubleOrNull() ?: 0.0
    val converted = remember(cat, num, fromIdx, toIdx) {
        val f = units.getOrElse(fromIdx) { units[0] }
        val t = units.getOrElse(toIdx) { units[1] }
        convertUnits(cat, num, f, t)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { c ->
                RetroActionButton(
                    label = c,
                    palette = palette,
                    fontProfile = fontProfile,
                    inverted = cat == c,
                    modifier = Modifier.weight(1f)
                ) {
                    cat = c
                    fromIdx = 0
                    toIdx = 1
                }
            }
        }

        OutlinedTextField(
            value = inputStr,
            onValueChange = { if (it.length <= 12) inputStr = it },
            singleLine = true,
            label = { Text("VALUE (${units.getOrElse(fromIdx) { "" }})", color = palette.secondaryText, fontFamily = fontProfile.fontFamily) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.primaryText,
                unfocusedTextColor = palette.primaryText,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            units.forEachIndexed { idx, u ->
                RetroActionButton(u, palette, Modifier.weight(1f), fontProfile, inverted = fromIdx == idx) { fromIdx = idx }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(14.dp)
        ) {
            Text("RESULT (${units.getOrElse(toIdx) { "" }})", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)
            Spacer(Modifier.height(4.dp))
            Text(
                text = String.format(Locale.US, "%.4f %s", converted, units.getOrElse(toIdx) { "" }),
                color = palette.primaryText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            units.forEachIndexed { idx, u ->
                RetroActionButton(u, palette, Modifier.weight(1f), fontProfile, inverted = toIdx == idx) { toIdx = idx }
            }
        }
    }
}

private fun convertUnits(cat: String, v: Double, from: String, to: String): Double {
    if (from == to) return v
    return when (cat) {
        "DISTANCE" -> {
            val meters = when (from) {
                "KM" -> v * 1000.0
                "MI" -> v * 1609.344
                "FT" -> v * 0.3048
                "CM" -> v * 0.01
                "IN" -> v * 0.0254
                else -> v
            }
            when (to) {
                "KM" -> meters / 1000.0
                "MI" -> meters / 1609.344
                "FT" -> meters / 0.3048
                "CM" -> meters / 0.01
                "IN" -> meters / 0.0254
                else -> meters
            }
        }
        "WEIGHT" -> {
            val kg = when (from) {
                "LB" -> v * 0.45359237
                "G" -> v * 0.001
                "OZ" -> v * 0.0283495
                else -> v
            }
            when (to) {
                "LB" -> kg / 0.45359237
                "G" -> kg / 0.001
                "OZ" -> kg / 0.0283495
                else -> kg
            }
        }
        "TEMP" -> {
            val c = when (from) {
                "°F" -> (v - 32.0) * 5.0 / 9.0
                "K" -> v - 273.15
                else -> v
            }
            when (to) {
                "°F" -> c * 9.0 / 5.0 + 32.0
                "K" -> c + 273.15
                else -> c
            }
        }
        else -> {
            val liters = when (from) {
                "GAL" -> v * 3.78541
                "ML" -> v * 0.001
                "FL OZ" -> v * 0.0295735
                else -> v
            }
            when (to) {
                "GAL" -> liters / 3.78541
                "ML" -> liters / 0.001
                "FL OZ" -> liters / 0.0295735
                else -> liters
            }
        }
    }
}

// ---------------------------------------------------------
// TOOL 2: 160+ CURRENCY CONVERTER (DAILY OFFLINE CACHE)
// ---------------------------------------------------------
@Composable
private fun CurrencyConverterView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    val context = LocalContext.current
    var rates by remember { mutableStateOf(loadCachedRates(context)) }
    var statusText by remember { mutableStateOf("OFFLINE CACHE READY (${rates.size} CURRENCIES)") }
    var amountStr by remember { mutableStateOf("100") }
    var fromCode by remember { mutableStateOf("USD") }
    var toCode by remember { mutableStateOf("INR") }
    var searchCode by remember { mutableStateOf("") }
    var selectingFrom by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val fresh = fetchDailyRates(context)
        if (fresh != null) {
            rates = fresh
            statusText = "UPDATED TODAY (${fresh.size} CURRENCIES)"
        }
    }

    val codes = remember(rates, searchCode) {
        rates.keys.sorted().filter { searchCode.isBlank() || it.contains(searchCode.uppercase()) }
    }
    val amt = amountStr.toDoubleOrNull() ?: 0.0
    val fromRate = rates[fromCode] ?: 1.0
    val toRate = rates[toCode] ?: 1.0
    val result = (amt / fromRate) * toRate

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(statusText, color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.fontFamily)

        OutlinedTextField(
            value = amountStr,
            onValueChange = { if (it.length <= 12) amountStr = it },
            singleLine = true,
            label = { Text("AMOUNT ($fromCode)", color = palette.secondaryText, fontFamily = fontProfile.fontFamily) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.primaryText,
                unfocusedTextColor = palette.primaryText,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(14.dp)
        ) {
            Text("$amt $fromCode =", color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily)
            Text(
                text = String.format(Locale.US, "%.2f %s", result, toCode),
                color = palette.primaryText,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RetroActionButton("FROM: $fromCode", palette, Modifier.weight(1f), fontProfile, inverted = selectingFrom) { selectingFrom = true }
            RetroActionButton("SWAP", palette, fontProfile = fontProfile) {
                val tmp = fromCode; fromCode = toCode; toCode = tmp
            }
            RetroActionButton("TO: $toCode", palette, Modifier.weight(1f), fontProfile, inverted = !selectingFrom) { selectingFrom = false }
        }

        OutlinedTextField(
            value = searchCode,
            onValueChange = { searchCode = it },
            placeholder = { Text("Filter 160+ currency codes (EUR, JPY, GBP...)", color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.primaryText,
                unfocusedTextColor = palette.primaryText,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border
            ),
            modifier = Modifier.fillMaxWidth()
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(codes.size) { idx ->
                val c = codes[idx]
                val active = if (selectingFrom) c == fromCode else c == toCode
                RetroActionButton(c, palette, fontProfile = fontProfile, inverted = active) {
                    if (selectingFrom) fromCode = c else toCode = c
                }
            }
        }
    }
}

private fun loadCachedRates(context: Context): Map<String, Double> {
    val prefs = context.getSharedPreferences("currency_cache", Context.MODE_PRIVATE)
    val raw = prefs.getString("rates_json", null)
    val baseFallback = mapOf(
        "USD" to 1.0, "INR" to 84.5, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 154.2,
        "AUD" to 1.53, "CAD" to 1.39, "SGD" to 1.34, "AED" to 3.67, "CHF" to 0.88,
        "CNY" to 7.24, "KRW" to 1395.0, "SAR" to 3.75, "BRL" to 5.78, "ZAR" to 18.1
    )
    if (raw.isNullOrBlank()) return baseFallback
    return runCatching {
        val obj = JSONObject(raw)
        buildMap {
            obj.keys().forEach { k -> put(k, obj.getDouble(k)) }
        }.ifEmpty { baseFallback }
    }.getOrDefault(baseFallback)
}

private suspend fun fetchDailyRates(context: Context): Map<String, Double>? = withContext(Dispatchers.IO) {
    runCatching {
        val prefs = context.getSharedPreferences("currency_cache", Context.MODE_PRIVATE)
        val lastFetch = prefs.getLong("last_fetch", 0L)
        if (System.currentTimeMillis() - lastFetch < 12 * 3600_000L && prefs.contains("rates_json")) {
            return@withContext loadCachedRates(context)
        }
        val conn = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
        }
        val body = conn.inputStream.bufferedReader().readText()
        val ratesObj = JSONObject(body).getJSONObject("rates")
        prefs.edit().putString("rates_json", ratesObj.toString()).putLong("last_fetch", System.currentTimeMillis()).apply()
        loadCachedRates(context)
    }.getOrNull()
}

// ---------------------------------------------------------
// TOOL 3: CALCULATOR (LAST SUM ABOVE ANSWER + BIG KEYS)
// ---------------------------------------------------------
@Composable
private fun RetroCalculatorView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    var lastSum by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var storedVal by remember { mutableDoubleStateOf(0.0) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    fun pressDigit(d: String) {
        current = if (current == "0" || resetOnNextDigit) {
            resetOnNextDigit = false
            d
        } else {
            (current + d).take(14)
        }
    }

    fun pressOp(op: String) {
        storedVal = current.toDoubleOrNull() ?: 0.0
        pendingOp = op
        lastSum = "$current $op"
        resetOnNextDigit = true
    }

    fun pressEquals() {
        val op = pendingOp ?: return
        val rhs = current.toDoubleOrNull() ?: 0.0
        val res = when (op) {
            "+" -> storedVal + rhs
            "-" -> storedVal - rhs
            "×" -> storedVal * rhs
            "÷" -> if (rhs != 0.0) storedVal / rhs else 0.0
            else -> rhs
        }
        lastSum = "$storedVal $op $rhs ="
        current = if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.4f", res).trimEnd('0').trimEnd('.')
        pendingOp = null
        resetOnNextDigit = true
    }

    val rows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = lastSum.ifEmpty { " " },
                color = palette.secondaryText,
                fontSize = 13.sp,
                fontFamily = fontProfile.fontFamily
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = current,
                color = palette.primaryText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily,
                maxLines = 1
            )
        }

        rows.forEach { row ->
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val weight = if (key == "0") 2f else 1f
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .background(if (key == "=") palette.primaryText else palette.surface)
                            .border(1.dp, palette.border)
                            .clickable {
                                when (key) {
                                    "C" -> { current = "0"; lastSum = ""; pendingOp = null }
                                    "⌫" -> current = if (current.length > 1) current.dropLast(1) else "0"
                                    "%" -> current = ((current.toDoubleOrNull() ?: 0.0) / 100.0).toString()
                                    "+", "-", "×", "÷" -> pressOp(key)
                                    "=" -> pressEquals()
                                    "." -> if (!current.contains(".")) current += "."
                                    else -> pressDigit(key)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key,
                            color = if (key == "=") palette.background else palette.primaryText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontProfile.headlineFamily
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// TOOL 4: COUNTDOWN & STOPWATCH ON ONE SCREEN
// ---------------------------------------------------------
@Composable
private fun TimerAndStopwatchView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    // Countdown state
    var remainingSec by remember { mutableIntStateOf(300) }
    var countdownRunning by remember { mutableStateOf(false) }

    // Stopwatch state
    var swMillis by remember { mutableLongStateOf(0L) }
    var swRunning by remember { mutableStateOf(false) }

    LaunchedEffect(countdownRunning) {
        while (countdownRunning && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
            if (remainingSec <= 0) countdownRunning = false
        }
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(100L)
            swMillis += 100L
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // TOP HALF: COUNTDOWN TIMER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("COUNTDOWN TIMER", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.headlineFamily)
            val m = remainingSec / 60
            val s = remainingSec % 60
            Text(
                text = String.format(Locale.US, "%02d:%02d", m, s),
                color = palette.primaryText,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 5, 15, 25).forEach { min ->
                    RetroActionButton("${min}M", palette, fontProfile = fontProfile) {
                        countdownRunning = false
                        remainingSec = min * 60
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroActionButton(if (countdownRunning) "PAUSE" else "START", palette, Modifier.weight(1f), fontProfile, inverted = true) {
                    if (remainingSec > 0) countdownRunning = !countdownRunning
                }
                RetroActionButton("RESET", palette, Modifier.weight(1f), fontProfile) {
                    countdownRunning = false
                    remainingSec = 300
                }
            }
        }

        // BOTTOM HALF: STOPWATCH
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("STOPWATCH", color = palette.secondaryText, fontSize = 10.sp, fontFamily = fontProfile.headlineFamily)
            val totalSec = swMillis / 1000
            val swM = totalSec / 60
            val swS = totalSec % 60
            val tenths = (swMillis % 1000) / 100
            Text(
                text = String.format(Locale.US, "%02d:%02d.%d", swM, swS, tenths),
                color = palette.primaryText,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontProfile.headlineFamily
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroActionButton(if (swRunning) "STOP" else "START", palette, Modifier.weight(1f), fontProfile, inverted = true) {
                    swRunning = !swRunning
                }
                RetroActionButton("ZERO", palette, Modifier.weight(1f), fontProfile) {
                    swRunning = false
                    swMillis = 0L
                }
            }
        }
    }
}

// ---------------------------------------------------------
// GAME 1: RETRO KEYPAD SNAKES
// ---------------------------------------------------------
@Composable
private fun SnakeGameView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    val gridSize = 16
    var snake by remember { mutableStateOf(listOf(8 to 8, 7 to 8, 6 to 8)) }
    var dir by remember { mutableStateOf(1 to 0) }
    var food by remember { mutableStateOf(12 to 8) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(gameOver) {
        while (!gameOver) {
            delay(180L)
            val head = snake.first()
            val next = ((head.first + dir.first + gridSize) % gridSize) to ((head.second + dir.second + gridSize) % gridSize)
            if (next in snake) {
                gameOver = true
            } else {
                val ate = next == food
                snake = listOf(next) + if (ate) snake else snake.dropLast(1)
                if (ate) {
                    score += 10
                    food = Random.nextInt(gridSize) to Random.nextInt(gridSize)
                }
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SCORE: $score", color = palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
            if (gameOver) {
                Text("GAME OVER - TAP RESTART", color = palette.primaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = fontProfile.fontFamily)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(palette.surface)
                .border(1.dp, palette.border)
        ) {
            val cell = size.width / gridSize
            // Food
            drawRect(palette.primaryText, Offset(food.first * cell + 2f, food.second * cell + 2f), Size(cell - 4f, cell - 4f))
            // Snake
            snake.forEach { (x, y) ->
                drawRect(palette.primaryText, Offset(x * cell + 1f, y * cell + 1f), Size(cell - 2f, cell - 2f))
            }
        }

        if (gameOver) {
            RetroActionButton("RESTART SNAKE", palette, Modifier.fillMaxWidth(), fontProfile, inverted = true) {
                snake = listOf(8 to 8, 7 to 8, 6 to 8)
                dir = 1 to 0
                score = 0
                gameOver = false
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RetroActionButton("2 ▲", palette, Modifier.width(96.dp), fontProfile) { if (dir.second != 1) dir = 0 to -1 }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RetroActionButton("4 ◀", palette, Modifier.width(96.dp), fontProfile) { if (dir.first != 1) dir = -1 to 0 }
                    RetroActionButton("6 ▶", palette, Modifier.width(96.dp), fontProfile) { if (dir.first != -1) dir = 1 to 0 }
                }
                RetroActionButton("8 ▼", palette, Modifier.width(96.dp), fontProfile) { if (dir.second != -1) dir = 0 to 1 }
            }
        }
    }
}

// ---------------------------------------------------------
// GAME 2: BRICKS (10 WALLS ON KEYPAD)
// ---------------------------------------------------------
@Composable
private fun BricksGameView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    val cols = 6
    val rows = 10 // Ten walls of bricks
    var wall by remember { mutableIntStateOf(1) }
    var bricks by remember { mutableStateOf(List(rows * cols) { true }) }
    var paddleX by remember { mutableFloatStateOf(0.4f) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.75f) }
    var vx by remember { mutableFloatStateOf(0.018f) }
    var vy by remember { mutableFloatStateOf(-0.022f) }
    var gameOver by remember { mutableStateOf(false) }

    LaunchedEffect(gameOver, wall) {
        while (!gameOver) {
            delay(28L)
            ballX += vx
            ballY += vy
            if (ballX <= 0.02f || ballX >= 0.98f) vx = -vx
            if (ballY <= 0.02f) vy = -vy

            // Brick collision in top 45%
            if (ballY < 0.45f) {
                val r = ((ballY / 0.45f) * rows).toInt().coerceIn(0, rows - 1)
                val c = (ballX * cols).toInt().coerceIn(0, cols - 1)
                val idx = r * cols + c
                if (bricks[idx]) {
                    bricks = bricks.toMutableList().also { it[idx] = false }
                    vy = -vy
                    if (bricks.none { it }) {
                        if (wall >= 10) {
                            gameOver = true
                        } else {
                            wall += 1
                            bricks = List(rows * cols) { true }
                            ballX = 0.5f; ballY = 0.75f
                        }
                    }
                }
            }

            // Paddle bounce
            if (ballY >= 0.88f && ballY <= 0.93f && ballX in (paddleX - 0.04f)..(paddleX + 0.24f)) {
                vy = -kotlin.math.abs(vy)
            } else if (ballY > 0.98f) {
                gameOver = true
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("WALL $wall / 10", color = palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
            Text("REMAINING: ${bricks.count { it }}", color = palette.secondaryText, fontSize = 11.sp, fontFamily = fontProfile.fontFamily)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(palette.surface)
                .border(1.dp, palette.border)
        ) {
            val bw = size.width / cols
            val bh = (size.height * 0.45f) / rows
            bricks.forEachIndexed { idx, alive ->
                if (alive) {
                    val r = idx / cols
                    val c = idx % cols
                    drawRect(palette.primaryText, Offset(c * bw + 2f, r * bh + 2f), Size(bw - 4f, bh - 4f))
                }
            }
            // Paddle
            drawRect(palette.primaryText, Offset(paddleX * size.width, size.height * 0.90f), Size(size.width * 0.20f, 8.dp.toPx()))
            // Ball
            drawRect(palette.primaryText, Offset(ballX * size.width - 5f, ballY * size.height - 5f), Size(10f, 10f))
        }

        if (gameOver) {
            RetroActionButton(if (wall >= 10 && bricks.none { it }) "10 WALLS CLEARED! PLAY AGAIN" else "GAME OVER - RETRY", palette, Modifier.fillMaxWidth(), fontProfile, inverted = true) {
                wall = 1
                bricks = List(rows * cols) { true }
                ballX = 0.5f; ballY = 0.75f
                gameOver = false
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RetroActionButton("4 ◀ LEFT", palette, Modifier.weight(1f), fontProfile) { paddleX = (paddleX - 0.14f).coerceIn(0f, 0.80f) }
                RetroActionButton("6 RIGHT ▶", palette, Modifier.weight(1f), fontProfile) { paddleX = (paddleX + 0.14f).coerceIn(0f, 0.80f) }
            }
        }
    }
}

// ---------------------------------------------------------
// GAME 3: PAIRS (20 CARDS -> FIND THE 10 PAIRS)
// ---------------------------------------------------------
@Composable
private fun PairsGameView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    val symbols = remember { listOf("★", "◆", "▲", "●", "■", "✚", "✦", "◈", "⬟", "❖") }
    var deck by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var matched by remember { mutableStateOf(emptySet<Int>()) }
    var flipped by remember { mutableStateOf(emptyList<Int>()) }
    var moves by remember { mutableIntStateOf(0) }

    LaunchedEffect(flipped) {
        if (flipped.size == 2) {
            delay(550L)
            val (a, b) = flipped
            if (deck[a] == deck[b]) {
                matched = matched + a + b
            }
            flipped = emptyList()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("PAIRS: ${matched.size / 2} / 10", color = palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
            Text("MOVES: $moves", color = palette.secondaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(20) { idx ->
                val isOpen = idx in matched || idx in flipped
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(if (idx in matched) palette.primaryText else palette.surface)
                        .border(1.dp, palette.border)
                        .clickable {
                            if (!isOpen && flipped.size < 2) {
                                flipped = flipped + idx
                                if (flipped.size == 2) moves += 1
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isOpen) deck[idx] else "?",
                        color = if (idx in matched) palette.background else palette.primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontProfile.headlineFamily
                    )
                }
            }
        }

        if (matched.size == 20) {
            RetroActionButton("ALL 10 PAIRS FOUND! NEW DECK", palette, Modifier.fillMaxWidth(), fontProfile, inverted = true) {
                deck = (symbols + symbols).shuffled()
                matched = emptySet()
                flipped = emptyList()
                moves = 0
            }
        }
    }
}

// ---------------------------------------------------------
// GAME 4: MINES (CLEAR THE BOARD OR HIT A MINE)
// ---------------------------------------------------------
@Composable
private fun MinesGameView(palette: LauncherPalette, fontProfile: LauncherFontProfile) {
    val size = 8
    val mineCount = 10
    var mines by remember { mutableStateOf(generateMines(size * size, mineCount)) }
    var revealed by remember { mutableStateOf(emptySet<Int>()) }
    var flagged by remember { mutableStateOf(emptySet<Int>()) }
    var flagMode by remember { mutableStateOf(false) }
    var exploded by remember { mutableStateOf(false) }

    fun adjacentMines(idx: Int): Int {
        val r = idx / size; val c = idx % size
        var count = 0
        for (dr in -1..1) for (dc in -1..1) {
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until size && nc in 0 until size && (nr * size + nc) in mines) count++
        }
        return count
    }

    fun revealCell(idx: Int) {
        if (idx in revealed || idx in flagged) return
        if (idx in mines) {
            exploded = true
            revealed = revealed + mines
            return
        }
        val stack = ArrayDeque<Int>()
        stack.add(idx)
        val nextRev = revealed.toMutableSet()
        while (stack.isNotEmpty()) {
            val cur = stack.removeFirst()
            if (!nextRev.add(cur)) continue
            if (adjacentMines(cur) == 0) {
                val r = cur / size; val c = cur % size
                for (dr in -1..1) for (dc in -1..1) {
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0 until size && nc in 0 until size) {
                        val nIdx = nr * size + nc
                        if (nIdx !in nextRev && nIdx !in mines) stack.add(nIdx)
                    }
                }
            }
        }
        revealed = nextRev
    }

    val won = !exploded && revealed.size == (size * size - mineCount)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("MINES: ${mineCount - flagged.size}", color = palette.primaryText, fontSize = 12.sp, fontFamily = fontProfile.fontFamily)
            RetroActionButton(if (flagMode) "MODE: FLAG [⚑]" else "MODE: DIG", palette, fontProfile = fontProfile, inverted = flagMode) {
                flagMode = !flagMode
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(size),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(size * size) { idx ->
                val isRev = idx in revealed
                val isFlag = idx in flagged
                val isMine = idx in mines
                val label = when {
                    isRev && isMine -> "✸"
                    isRev -> adjacentMines(idx).let { if (it == 0) "" else it.toString() }
                    isFlag -> "⚑"
                    else -> ""
                }
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(if (isRev) palette.background else palette.surface)
                        .border(1.dp, palette.border)
                        .clickable {
                            if (exploded || won) return@clickable
                            if (flagMode) {
                                flagged = if (isFlag) flagged - idx else flagged + idx
                            } else {
                                revealCell(idx)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = palette.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontProfile.fontFamily,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (exploded || won) {
            RetroActionButton(if (won) "BOARD CLEARED! PLAY AGAIN" else "HIT A MINE! RESTART", palette, Modifier.fillMaxWidth(), fontProfile, inverted = true) {
                mines = generateMines(size * size, mineCount)
                revealed = emptySet()
                flagged = emptySet()
                exploded = false
            }
        }
    }
}

private fun generateMines(total: Int, count: Int): Set<Int> =
    (0 until total).shuffled().take(count).toSet()

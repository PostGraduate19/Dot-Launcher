package dev.yourname.dotlauncher.ui.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SavedCity(
    val name: String,
    val admin1: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
) {
    fun displayLabel(): String = listOf(name, admin1, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class CachedWeather(
    val tempCelsius: Double,
    val weatherCode: Int,
    val sunriseIso: String,
    val sunsetIso: String,
    val updatedAtMillis: Long
) {
    fun summary(): String {
        val desc = when (weatherCode) {
            0 -> "Clear"
            1, 2, 3 -> "Cloudy"
            45, 48 -> "Fog"
            51, 53, 55, 61, 63, 65 -> "Rain"
            71, 73, 75 -> "Snow"
            80, 81, 82 -> "Showers"
            95, 96, 99 -> "Storm"
            else -> "Wx $weatherCode"
        }
        return "${tempCelsius.toInt()}C $desc"
    }
}

object OpenMeteoClient {

    suspend fun searchCity(query: String): List<SavedCity> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=en&format=json"
        val json = httpGet(url) ?: return@withContext emptyList()
        val results = JSONObject(json).optJSONArray("results") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                add(
                    SavedCity(
                        name = obj.optString("name"),
                        admin1 = obj.optString("admin1", ""),
                        country = obj.optString("country", ""),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        timezone = obj.optString("timezone", "auto")
                    )
                )
            }
        }
    }

    suspend fun fetchWeather(city: SavedCity): CachedWeather? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${city.latitude}&longitude=${city.longitude}" +
            "&current=temperature_2m,weather_code" +
            "&daily=sunrise,sunset&timezone=auto&forecast_days=1"
        val json = httpGet(url) ?: return@withContext null
        val root = JSONObject(json)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")
        CachedWeather(
            tempCelsius = current.getDouble("temperature_2m"),
            weatherCode = current.getInt("weather_code"),
            sunriseIso = daily.getJSONArray("sunrise").getString(0),
            sunsetIso = daily.getJSONArray("sunset").getString(0),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun httpGet(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode == 200) conn.inputStream.bufferedReader().readText() else null
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}


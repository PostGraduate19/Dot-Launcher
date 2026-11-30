package dev.yourname.dotlauncher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import java.time.LocalDate

data class DevicePulseSnapshot(
    val stepsToday: Int,
    val estimatedCalories: Int,
    val longestBreakMinutes: Int,
    val unlocksToday: Int
)

/**
 * Tracks Steps, Estimated Calories, Longest Break, Unlocks, and dispatches
 * zero-permission Media Play/Pause/Prev/Next controls.
 */
object DevicePulseTracker {

    fun hasStepPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun recordUnlockAndComputePulse(context: Context): DevicePulseSnapshot {
        val prefs = context.getSharedPreferences("device_pulse", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString("date", "")
        val now = System.currentTimeMillis()

        var unlocks = if (storedDate == today) prefs.getInt("unlocks", 0) else 0
        var longestBreakMin = if (storedDate == today) prefs.getInt("longest_break_min", 0) else 0
        val lastActiveAt = prefs.getLong("last_active_at", now)

        val gapMin = ((now - lastActiveAt) / 60_000L).toInt().coerceAtLeast(0)
        if (gapMin > longestBreakMin && gapMin < 720) {
            longestBreakMin = gapMin
        }
        unlocks += 1

        val stepsToday = prefs.getInt("steps_today_$today", 0)
        val calories = (stepsToday * 0.04f).toInt()

        prefs.edit()
            .putString("date", today)
            .putInt("unlocks", unlocks)
            .putInt("longest_break_min", longestBreakMin)
            .putLong("last_active_at", now)
            .apply()

        return DevicePulseSnapshot(
            stepsToday = stepsToday,
            estimatedCalories = calories,
            longestBreakMinutes = longestBreakMin,
            unlocksToday = unlocks
        )
    }

    fun markHomePause(context: Context) {
        context.getSharedPreferences("device_pulse", Context.MODE_PRIVATE)
            .edit()
            .putLong("last_active_at", System.currentTimeMillis())
            .apply()
    }

    fun sampleStepSensorOnce(context: Context, onUpdated: (DevicePulseSnapshot) -> Unit) {
        if (!hasStepPermission(context)) return
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val stepSensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                sm.unregisterListener(this)
                val totalBootSteps = event.values.firstOrNull()?.toInt() ?: return
                val prefs = context.getSharedPreferences("device_pulse", Context.MODE_PRIVATE)
                val today = LocalDate.now().toString()
                val baselineKey = "baseline_steps_$today"
                val baseline = if (prefs.contains(baselineKey)) {
                    prefs.getInt(baselineKey, totalBootSteps)
                } else {
                    prefs.edit().putInt(baselineKey, totalBootSteps).apply()
                    totalBootSteps
                }
                val stepsToday = (totalBootSteps - baseline).coerceAtLeast(0)
                prefs.edit().putInt("steps_today_$today", stepsToday).apply()
                onUpdated(recordUnlockAndComputePulse(context))
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun sendMediaKey(context: Context, keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }
}


package dev.yourname.dotlauncher.service

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import dev.yourname.dotlauncher.data.AppDatabase
import dev.yourname.dotlauncher.data.DailyAppUsageEntity
import kotlinx.coroutines.*
import java.time.LocalDate

class AppTimerForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var overlayView: View? = null
    private var countdownTimer: CountDownTimer? = null

    private var targetPkg: String = ""
    private var sessionRemainingSec: Int = -1
    private var dailyLimitMinutes: Int? = null
    private var lastKnownForegroundPkg: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        targetPkg = intent?.getStringExtra(EXTRA_PACKAGE) ?: return START_NOT_STICKY
        sessionRemainingSec = intent.getIntExtra(EXTRA_SESSION_SECONDS, -1)
        val rawDaily = intent.getIntExtra(EXTRA_DAILY_LIMIT_MIN, -1)
        dailyLimitMinutes = if (rawDaily > 0) rawDaily else null
        lastKnownForegroundPkg = targetPkg

        startForeground(NOTIF_ID, buildNotification("Monitoring: $targetPkg"))
        startMonitoringLoop()
        return START_NOT_STICKY
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        val usageStatsManager = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        val dao = AppDatabase.get(this).appControlDao()

        monitorJob = scope.launch {
            // Brief grace period while target app opens
            delay(2500L)
            while (isActive) {
                delay(1000L)
                if (!powerManager.isInteractive) continue

                val fgPkg = queryCurrentForegroundPackage(usageStatsManager)
                if (fgPkg != null) lastKnownForegroundPkg = fgPkg

                if (lastKnownForegroundPkg != targetPkg) {
                    stopSelf()
                    return@launch
                }

                val today = LocalDate.now().toString()
                dao.incrementUsedSeconds(targetPkg, today, 1)

                if (sessionRemainingSec > 0) sessionRemainingSec--

                val usage = dao.getDailyUsage(targetPkg, today)
                    ?: DailyAppUsageEntity(targetPkg, today)

                val dailyExceeded = dailyLimitMinutes?.let { limitMin ->
                    usage.usedSeconds >= (limitMin * 60 + usage.extraSecondsGranted)
                } ?: false

                val sessionExceeded = sessionRemainingSec == 0

                if (sessionExceeded || dailyExceeded) {
                    withContext(Dispatchers.Main) {
                        showFiveSecondPrompt(
                            extensionsLeft = usage.remainingExtensions(),
                            reason = if (dailyExceeded) "DAILY LIMIT REACHED" else "SESSION TIME UP"
                        )
                    }
                    return@launch
                }
            }
        }
    }

    private fun queryCurrentForegroundPackage(usm: UsageStatsManager): String? {
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - 5000L, now)
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }

    private fun showFiveSecondPrompt(extensionsLeft: Int, reason: String) {
        if (!Settings.canDrawOverlays(this)) {
            returnToHomeAndStop()
            return
        }
        removeOverlay()

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(64, 64, 64, 64)
        }

        val title = TextView(this).apply {
            text = reason
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
        }

        val countdownView = TextView(this).apply {
            text = "Closing in 5s..."
            setTextColor(Color.LTGRAY)
            textSize = 16f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 32)
        }

        container.addView(title)
        container.addView(countdownView)

        if (extensionsLeft > 0) {
            val subtitle = TextView(this).apply {
                text = "Important? Extend ($extensionsLeft/3 left today):"
                setTextColor(Color.GRAY)
                textSize = 13f
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 20)
            }
            container.addView(subtitle)

            val btnRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            listOf(5, 10, 15).forEach { mins ->
                val btn = Button(this).apply {
                    text = "+${mins}m"
                    setBackgroundColor(Color.DKGRAY)
                    setTextColor(Color.WHITE)
                    typeface = Typeface.MONOSPACE
                    setOnClickListener { grantExtension(mins) }
                }
                btnRow.addView(btn)
            }
            container.addView(btnRow)
        } else {
            val lockedMsg = TextView(this).apply {
                text = "All 3 extensions used today."
                setTextColor(Color.GRAY)
                textSize = 14f
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
            }
            container.addView(lockedMsg)
        }

        val closeBtn = Button(this).apply {
            text = "RETURN HOME NOW"
            setBackgroundColor(Color.BLACK)
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            setOnClickListener { returnToHomeAndStop() }
        }
        container.addView(closeBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        )

        wm.addView(container, params)
        overlayView = container

        countdownTimer = object : CountDownTimer(5000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secs = ((millisUntilFinished + 999) / 1000).toInt()
                countdownView.text = "Closing in ${secs}s..."
            }
            override fun onFinish() {
                returnToHomeAndStop()
            }
        }.start()
    }

    private fun grantExtension(extraMinutes: Int) {
        countdownTimer?.cancel()
        removeOverlay()

        scope.launch {
            val today = LocalDate.now().toString()
            val dao = AppDatabase.get(this@AppTimerForegroundService).appControlDao()
            val granted = dao.tryConsumeExtension(
                packageName = targetPkg,
                dateKey = today,
                extraSeconds = extraMinutes * 60,
                maxExtensions = DailyAppUsageEntity.MAX_DAILY_EXTENSIONS
            )
            if (granted) {
                sessionRemainingSec = extraMinutes * 60
                startMonitoringLoop()
            } else {
                withContext(Dispatchers.Main) { returnToHomeAndStop() }
            }
        }
    }

    private fun returnToHomeAndStop() {
        countdownTimer?.cancel()
        removeOverlay()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        stopSelf()
    }

    private fun removeOverlay() {
        overlayView?.let {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            runCatching { wm.removeView(it) }
            overlayView = null
        }
    }

    private fun buildNotification(text: String): Notification {
        val channelId = "DOT-LAUNCHER_timer"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Conscious App Timer", NotificationManager.IMPORTANCE_LOW)
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("DOT-LAUNCHER Timer")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        countdownTimer?.cancel()
        monitorJob?.cancel()
        removeOverlay()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_pkg"
        const val EXTRA_SESSION_SECONDS = "extra_session_sec"
        const val EXTRA_DAILY_LIMIT_MIN = "extra_daily_min"
        private const val NOTIF_ID = 101
    }
}


package dev.yourname.dotlauncher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import dev.yourname.dotlauncher.data.LauncherSettings
import dev.yourname.dotlauncher.data.SettingsStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap

class CalmNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val recentSenderHits = ConcurrentHashMap<String, MutableList<Long>>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        if (notification.packageName == packageName) return

        serviceScope.launch {
            val settings = runCatching { SettingsStore(applicationContext).settingsFlow.first() }
                .getOrElse { LauncherSettings() }
            if (!settings.dndEnabled) return@launch

            val extras = notification.notification?.extras
            val sender = (extras?.getString(Notification.EXTRA_TITLE) ?: notification.packageName).trim()
            val body = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val now = System.currentTimeMillis()

            // Track repeated messages/calls from the same contact within 10 minutes
            val hitKey = "${notification.packageName}:${sender.lowercase()}"
            val timestamps = recentSenderHits.getOrPut(hitKey) { mutableListOf() }
            synchronized(timestamps) {
                timestamps.removeAll { now - it > 10 * 60_000L }
                timestamps.add(now)
            }
            val hitCount = synchronized(timestamps) { timestamps.size }

            // Rule 3: 3x repeated msg or call breaks through even the highest DND mode ("NONE")
            if (settings.dndRepeatThreeEnabled && hitCount >= 3) {
                emitUrgentBreakthrough(sender, body)
                return@launch
            }

            // Rule 2: Priority contacts check
            val isPriorityContact = settings.dndPriorityContacts.any { contact ->
                sender.contains(contact, ignoreCase = true)
            }

            when (settings.dndMode) {
                "NONE" -> {
                    // Complete shutoff except 3x repeated urgent breakthrough above
                    runCatching { cancelNotification(notification.key) }
                }

                "PRIORITY" -> {
                    if (!settings.dndPriorityEnabled || !isPriorityContact) {
                        runCatching { cancelNotification(notification.key) }
                    }
                }

                "MUTE" -> {
                    if (settings.dndPriorityEnabled && !isPriorityContact) {
                        runCatching { cancelNotification(notification.key) }
                        return@launch
                    }
                    // Cancel immediate sound/banner and re-deliver silently after delay (90s default or 15/30/45/60m batch)
                    runCatching { cancelNotification(notification.key) }
                    val delayMillis = if (settings.dndDelayEnabled) {
                        settings.dndDelayMinutes * 60_000L
                    } else {
                        90_000L
                    }
                    delay(delayMillis)
                    emitSilentSummary(sender, body)
                }
            }
        }
    }

    private fun emitSilentSummary(sender: String, body: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "DOT-LAUNCHER_silent_digest"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "DOT-LAUNCHER Silent Digest", NotificationManager.IMPORTANCE_LOW).apply {
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(sender)
            .setContentText(body.ifBlank { "Delayed notification" })
            .setSilent(true)
            .setAutoCancel(true)
            .build()
        nm.notify((sender.hashCode() and 0x7FFFFFFF), notif)
    }

    private fun emitUrgentBreakthrough(sender: String, body: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "DOT-LAUNCHER_urgent_breakthrough"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Urgent 3x Repeat Alert", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("URGENT (3x): $sender")
            .setContentText(body.ifBlank { "Repeated 3 times while in DND" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(999_001, notif)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

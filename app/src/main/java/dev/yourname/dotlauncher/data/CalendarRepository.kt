package dev.yourname.dotlauncher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CalendarEventItem(
    val eventId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val isRecentPast: Boolean,
    val isOngoing: Boolean
) {
    fun formattedTime(): String {
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
        return when {
            allDay -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(beginMillis)) + " ALL DAY"
            isOngoing -> "NOW - " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(endMillis))
            beginMillis < now -> "RECENT " + fmt.format(Date(beginMillis))
            else -> fmt.format(Date(beginMillis))
        }
    }
}

object CalendarRepository {

    fun hasCalendarPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Queries CalendarContract.Instances for recent events (past 24 hours)
     * and upcoming events (next 48 hours), expanding recurring occurrences.
     */
    suspend fun loadRecentAndUpcomingEvents(
        context: Context,
        pastHours: Long = 24L,
        futureHours: Long = 48L,
        maxItems: Int = 5
    ): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission(context)) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val startMillis = now - pastHours * 3600_000L
        val endMillis = now + futureHours * 3600_000L

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMillis)
        ContentUris.appendId(uriBuilder, endMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )

        val selection = "${CalendarContract.Instances.VISIBLE} = 1"
        val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"

        val items = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext()) {
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "(Untitled)"
                    items.add(
                        CalendarEventItem(
                            eventId = cursor.getLong(idIdx),
                            title = title,
                            beginMillis = begin,
                            endMillis = end,
                            allDay = cursor.getInt(allDayIdx) == 1,
                            isRecentPast = end < now,
                            isOngoing = begin <= now && end >= now
                        )
                    )
                }
            }
        }

        // Prioritize ongoing & upcoming, while keeping the most recent past event visible
        val recentPast = items.filter { it.isRecentPast }.takeLast(2)
        val ongoingAndNext = items.filter { !it.isRecentPast }.take(maxItems - recentPast.size.coerceAtMost(2))
        (recentPast + ongoingAndNext).take(maxItems)
    }
}


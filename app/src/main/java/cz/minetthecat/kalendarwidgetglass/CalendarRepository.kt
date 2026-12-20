package cz.minetthecat.kalendarwidgetglass

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class CalEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
)

object CalendarRepository {

    private const val LOOKAHEAD_DAYS = 30L

    /** Vrátí nejbližší události (včetně právě probíhajících) z kalendářů synchronizovaných v telefonu. */
    fun nextEvents(context: Context, count: Int = 2): List<CalEvent> {
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, now + LOOKAHEAD_DAYS * 24L * 60L * 60L * 1000L)
        }.build()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,   // 0
            CalendarContract.Instances.TITLE,      // 1
            CalendarContract.Instances.BEGIN,      // 2
            CalendarContract.Instances.END,        // 3
            CalendarContract.Instances.ALL_DAY,    // 4
        )
        // Jen viditelné kalendáře a ne odmítnuté události
        val selection = "${CalendarContract.Instances.VISIBLE} = 1 AND " +
            "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != " +
            "${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED}"
        val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"

        val result = ArrayList<CalEvent>(count)
        try {
            context.contentResolver.query(uri, projection, selection, null, sortOrder)?.use { c ->
                while (c.moveToNext() && result.size < count) {
                    val title = c.getString(1)?.takeIf { it.isNotBlank() }
                        ?: context.getString(R.string.event_no_title)
                    result += CalEvent(
                        id = c.getLong(0),
                        title = title,
                        begin = c.getLong(2),
                        end = c.getLong(3),
                        allDay = c.getInt(4) == 1,
                    )
                }
            }
        } catch (e: SecurityException) {
            return emptyList() // oprávnění bylo mezitím odebráno
        }
        return result
    }
}

object EventFormatter {

    private val CZ = Locale("cs", "CZ")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", CZ)
    private val dateFmt = DateTimeFormatter.ofPattern("EEE d. M.", CZ)

    fun whenText(ev: CalEvent, now: Long = System.currentTimeMillis()): String {
        // Celodenní události jsou v kalendáři uložené v UTC
        if (ev.allDay) {
            val startDate = Instant.ofEpochMilli(ev.begin).atZone(ZoneOffset.UTC).toLocalDate()
            return "${dayLabel(startDate)} · celý den"
        }
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochMilli(ev.begin).atZone(zone)
        val end = Instant.ofEpochMilli(ev.end).atZone(zone)
        if (ev.begin <= now) {
            return "Právě probíhá · do ${end.format(timeFmt)}"
        }
        return "${dayLabel(start.toLocalDate())} · ${start.format(timeFmt)} – ${end.format(timeFmt)}"
    }

    private fun dayLabel(date: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(LocalDate.now(), date)
        return when {
            diff <= 0L -> "Dnes"
            diff == 1L -> "Zítra"
            else -> date.format(dateFmt)
        }
    }
}

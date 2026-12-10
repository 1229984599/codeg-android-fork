package app.codeg.android.core.common

import android.content.Context
import app.codeg.android.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Compact relative-time formatting for dense list rows, ported from the iOS
 * `RelativeTime`. No third-party dependency — plain `java.time` arithmetic.
 *
 * Takes a [Context] because the words are the user's, not ours: "now" / "5m" / "2h" here,
 * "刚刚" / "5 分钟" / "2 小时" there. The pattern of the past-a-week date is built per call
 * from the context's locale as well — holding one formatter in a field froze the language
 * the process started in, so a reader who switched to Chinese kept getting "Mar 5".
 */
object RelativeTime {
    private const val LOCALE_CACHE_LIMIT = 4
    private val monthDayCache = HashMap<Locale, DateTimeFormatter>()

    /**
     * Ultra-compact magnitude: "now", "5m", "2h", "6d", then a short date
     * ("Mar 5" / "3月5日") past a week. No "ago"/"in" suffix (iOS `RelativeTime.compact`).
     */
    fun compact(context: Context, instant: Instant, now: Instant = Instant.now()): String {
        val seconds = now.epochSecond - instant.epochSecond
        if (seconds < 60) return context.getString(R.string.relative_now)
        val minutes = seconds / 60
        if (minutes < 60) return context.resources.getQuantityString(R.plurals.relative_minutes, minutes.toInt(), minutes)
        val hours = minutes / 60
        if (hours < 24) return context.resources.getQuantityString(R.plurals.relative_hours, hours.toInt(), hours)
        val days = hours / 24
        if (days < 7) return context.resources.getQuantityString(R.plurals.relative_days, days.toInt(), days)
        return monthDay(context).format(instant.atZone(ZoneId.systemDefault()))
    }

    private fun monthDay(context: Context): DateTimeFormatter {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        monthDayCache[locale]?.let { return it }
        val formatter = DateTimeFormatter.ofPattern(context.getString(R.string.relative_date_pattern), locale)
        // A handful of languages is all this app ships; the cap is only so a pathological
        // locale-flapping test cannot grow the map without bound.
        if (monthDayCache.size >= LOCALE_CACHE_LIMIT) monthDayCache.clear()
        monthDayCache[locale] = formatter
        return formatter
    }
}

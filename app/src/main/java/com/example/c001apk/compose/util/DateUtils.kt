package com.example.c001apk.compose.util

import com.example.c001apk.compose.R
import com.example.c001apk.compose.c001Application
import com.example.c001apk.compose.logic.settings.AppLanguage
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object DateUtils {
    private const val ONE_MINUTE = 60L
    private const val ONE_HOUR = 3600L
    private const val ONE_DAY = 86400L
    private const val ONE_MONTH = 2592000L

    private val formatterCache = ConcurrentHashMap<Pair<String, Locale>, DateTimeFormatter>()

    private fun formatterFor(pattern: String, locale: Locale): DateTimeFormatter =
        formatterCache.getOrPut(pattern to locale) { DateTimeFormatter.ofPattern(pattern, locale) }

    @JvmStatic
    fun fromToday(time: Long): String {
        val context = AppLanguage.wrap(c001Application)
        val nowSeconds = System.currentTimeMillis() / 1000
        val ago = (nowSeconds - time).coerceAtLeast(0)
        if (ago == 0L) return context.getString(R.string.time_just_now)
        val relative = when {
            ago < ONE_MINUTE -> R.plurals.time_seconds_ago to ago
            ago <= ONE_HOUR -> R.plurals.time_minutes_ago to ago / ONE_MINUTE
            ago <= ONE_DAY -> R.plurals.time_hours_ago to ago / ONE_HOUR
            ago <= ONE_MONTH -> R.plurals.time_days_ago to ago / ONE_DAY
            else -> null
        }
        if (relative != null) {
            val (resource, count) = relative
            return context.resources.getQuantityString(resource, count.toInt(), count)
        }
        val zone = ZoneId.systemDefault()
        val nowDate = ZonedDateTime.ofInstant(Instant.ofEpochSecond(nowSeconds), zone)
        val targetDate = ZonedDateTime.ofInstant(Instant.ofEpochSecond(time), zone)
        val sameYear = nowDate.year == targetDate.year
        val pattern = context.getString(if (sameYear) R.string.time_date_pattern else R.string.time_full_date_pattern)
        val locale = context.resources.configuration.locales[0]
        return formatterFor(pattern, locale).format(targetDate)
    }

    fun timeStamp2Date(time: Long): String {
        val locale = AppLanguage.wrap(c001Application).resources.configuration.locales[0]
        val dateTime = ZonedDateTime.ofInstant(Instant.ofEpochSecond(time), ZoneId.systemDefault())
        return formatterFor("yyyy-MM-dd HH:mm:ss", locale).format(dateTime)
    }
}

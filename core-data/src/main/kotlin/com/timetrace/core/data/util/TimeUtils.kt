package com.timetrace.core.data.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * All day boundaries in the app are "start of local day" epoch millis, which keeps
 * grouping by day correct across DST shifts and time-zone changes.
 */
object TimeUtils {

    val zone: ZoneId get() = ZoneId.systemDefault()

    fun startOfDay(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    fun endOfDay(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().plusDays(1)
            .atStartOfDay(zone).toInstant().toEpochMilli() - 1

    fun startOfDay(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun toLocalDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun toLocalDateTime(millis: Long): LocalDateTime = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()

    fun today(): Long = startOfDay(System.currentTimeMillis())

    fun shiftDays(millis: Long, days: Long): Long = startOfDay(toLocalDate(millis).plusDays(days))

    fun shiftMonths(millis: Long, months: Long): Long = startOfDay(toLocalDate(millis).plusMonths(months))

    fun daysBetween(from: Long, to: Long): Long =
        ChronoUnit.DAYS.between(toLocalDate(from), toLocalDate(to))

    fun isToday(millis: Long): Boolean = startOfDay(millis) == today()

    /** "今天" / "昨天" / "明天" / "9月30日 周三" */
    fun describeDay(millis: Long): String {
        val delta = daysBetween(today(), millis)
        return when (delta) {
            0L -> "今天"
            -1L -> "昨天"
            1L -> "明天"
            else -> {
                val d = toLocalDate(millis)
                "%d月%d日 %s".format(d.monthValue, d.dayOfMonth, weekdayLabel(d))
            }
        }
    }

    fun weekdayLabel(date: LocalDate): String =
        when (date.dayOfWeek.value) {
            1 -> "周一"; 2 -> "周二"; 3 -> "周三"; 4 -> "周四"
            5 -> "周五"; 6 -> "周六"; else -> "周日"
        }

    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy年M月d日")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun formatTime(millis: Long): String = toLocalDateTime(millis).format(timeFmt)
    fun formatDate(millis: Long): String = toLocalDateTime(millis).format(dateFmt)
    fun formatDateTime(millis: Long): String = toLocalDateTime(millis).format(dateTimeFmt)

    /** Short "刚刚 / 5 分钟前 / 昨天 / 9月30日" stamp for list cards. */
    fun formatRelative(millis: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - millis
        return when {
            diff < 60_000L -> "刚刚"
            diff < 3_600_000L -> "%d 分钟前".format(diff / 60_000L)
            isToday(millis) -> formatTime(millis)
            daysBetween(millis, now) == 1L -> "昨天"
            diff < 7 * 86_400_000L -> "%d 天前".format(diff / 86_400_000L)
            else -> {
                val d = toLocalDate(millis)
                "%d月%d日".format(d.monthValue, d.dayOfMonth)
            }
        }
    }

    /** Minutes and seconds for the pomodoro ring, e.g. "24:59". */
    fun formatCountdown(millis: Long): String {
        val total = (millis / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(total / 60, total % 60)
    }
}

package com.fitbandtracker.app.domain.usecase

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object DateUtils {
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val shortLabelFormatter = DateTimeFormatter.ofPattern("dd/MM")

    fun todayIso(): String = LocalDate.now().format(isoFormatter)

    fun yesterdayIso(fromIso: String = todayIso()): String =
        LocalDate.parse(fromIso, isoFormatter).minusDays(1).format(isoFormatter)

    fun daysAgoIso(days: Long, fromIso: String = todayIso()): String =
        LocalDate.parse(fromIso, isoFormatter).minusDays(days).format(isoFormatter)

    fun shortLabel(isoDate: String): String =
        runCatching { LocalDate.parse(isoDate, isoFormatter).format(shortLabelFormatter) }
            .getOrDefault(isoDate)

    fun dateSequence(days: Int, endDateIso: String = todayIso()): List<String> {
        val end = LocalDate.parse(endDateIso, isoFormatter)
        return (days - 1 downTo 0).map { offset ->
            end.minusDays(offset.toLong()).format(isoFormatter)
        }
    }
}

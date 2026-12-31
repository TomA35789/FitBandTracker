package com.fitbandtracker.app.domain.usecase

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val frenchIntFormat: NumberFormat
        get() = NumberFormat.getIntegerInstance(Locale.FRANCE)

    private val frenchDecimalFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(Locale.FRANCE).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 1
        }

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
        .withZone(ZoneId.systemDefault())

    private val longDateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)

    fun formatInt(value: Int): String = frenchIntFormat.format(value)

    fun formatDecimal(value: Double): String = frenchDecimalFormat.format(value)

    fun formatTime(epochMillis: Long): String =
        timeFormatter.format(Instant.ofEpochMilli(epochMillis))

    fun formatTodayFrenchLong(): String {
        val raw = LocalDate.now().format(longDateFormatter)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRANCE) else it.toString() }
    }

    fun greetingFrench(): String {
        val hour = LocalTime.now().hour
        return when {
            hour in 5..11 -> "Bonjour"
            hour in 12..17 -> "Bon après-midi"
            else -> "Bonsoir"
        }
    }

    fun formatRelativeTime(epochMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis == null || epochMillis <= 0L) return "Aucune mesure"
        val diffMin = ((nowMillis - epochMillis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "À l'instant"
            diffMin < 60L -> "Il y a $diffMin min"
            diffMin < 24 * 60L -> {
                val hours = diffMin / 60L
                val remMin = diffMin % 60L
                if (remMin == 0L) "Il y a ${hours}h" else "Il y a ${hours}h${remMin.toString().padStart(2, '0')}"
            }
            else -> "Le ${formatTime(epochMillis)}"
        }
    }
}

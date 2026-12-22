package com.attan.forge.core.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object FormatUtils {
    private val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val shortDateFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
    private val monthDayFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val dayAbbrFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

    fun formatWeight(kg: Float?): String {
        if (kg == null) return "—"
        return if (abs(kg - kg.roundToInt()) < 0.01f) {
            "${kg.roundToInt()}"
        } else {
            String.format(Locale.ENGLISH, "%.2f", kg).trimEnd('0').trimEnd('.')
        }
    }

    fun formatWeightKg(kg: Float?): String = if (kg == null) "—" else "${formatWeight(kg)} kg"

    fun formatSigned(value: Float?, unit: String = "", decimals: Int = 1): String {
        if (value == null) return "—"
        val prefix = if (value > 0.001f) "+" else ""
        val pattern = "%.${decimals}f"
        return "$prefix${String.format(Locale.ENGLISH, pattern, value)}$unit"
    }

    fun formatTimer(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val m = clamped / 60
        val s = clamped % 60
        return String.format(Locale.ENGLISH, "%d:%02d", m, s)
    }

    fun formatElapsed(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        return if (h > 0) {
            String.format(Locale.ENGLISH, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ENGLISH, "%02d:%02d", m, s)
        }
    }

    fun formatVolume(volumeKg: Float): String {
        return if (volumeKg >= 1000f) {
            String.format(Locale.ENGLISH, "%.2ft", volumeKg / 1000f)
        } else {
            "${volumeKg.roundToInt()} kg"
        }
    }

    fun shortDate(dateStr: String): String = runCatching {
        LocalDate.parse(dateStr, isoFmt).format(shortDateFmt)
    }.getOrDefault(dateStr)

    fun monthDay(dateStr: String): String = runCatching {
        LocalDate.parse(dateStr, isoFmt).format(monthDayFmt)
    }.getOrDefault(dateStr)

    fun dayAbbr(dateStr: String): String = runCatching {
        LocalDate.parse(dateStr, isoFmt).format(dayAbbrFmt)
    }.getOrDefault("")

    fun parseDate(dateStr: String): LocalDate = runCatching {
        LocalDate.parse(dateStr, isoFmt)
    }.getOrDefault(LocalDate.now())

    /**
     * Plan Day 1..7 relative to planStartDate (Wed, 2026-12-23 => Day 1).
     * If today is before start date, returns 1 so the user can preview Day 1 clearly.
     */
    fun planDayNumberForDate(date: LocalDate, startDate: LocalDate): Int {
        val diff = ChronoUnit.DAYS.between(startDate, date)
        if (diff < 0) return 1
        return ((diff % 7L).toInt()) + 1
    }

    fun planWeekNumberForDate(date: LocalDate, startDate: LocalDate): Int {
        val diff = ChronoUnit.DAYS.between(startDate, date)
        if (diff < 0) return 1
        return ((diff / 7L).toInt()) + 1
    }

    fun isPhotoDueDate(date: LocalDate, startDate: LocalDate): Boolean {
        val diff = ChronoUnit.DAYS.between(startDate, date)
        return diff >= 0 && diff % 3L == 0L
    }

    fun isMeasurementDueDate(date: LocalDate, startDate: LocalDate): Boolean {
        // Matches sheet: every Wednesday (same day-of-week as start date 2026-12-23)
        return date.dayOfWeek == DayOfWeek.WEDNESDAY ||
            (ChronoUnit.DAYS.between(startDate, date) >= 0 && ChronoUnit.DAYS.between(startDate, date) % 7L == 0L)
    }

    fun estimate1RM(weightKg: Float, reps: Int): Float {
        if (weightKg <= 0f || reps <= 0) return 0f
        if (reps == 1) return weightKg
        // Epley formula
        return weightKg * (1f + reps / 30f)
    }

    fun csvEscape(raw: String): String {
        val needsQuote = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        return if (needsQuote) "\"${raw.replace("\"", "\"\"")}\"" else raw
    }

    /**
     * Plate calculator per side for standard gym plates (kg).
     */
    data class PlateLoad(
        val barKg: Float,
        val targetTotalKg: Float,
        val perSidePlates: List<Float>,
        val achievedTotalKg: Float,
        val remainderKg: Float,
    )

    private val standardPlates = listOf(20f, 15f, 10f, 5f, 2.5f, 1.25f)

    fun calculatePlates(targetTotalKg: Float, barKg: Float = 20f): PlateLoad {
        if (targetTotalKg <= barKg) {
            return PlateLoad(barKg, targetTotalKg, emptyList(), barKg, (barKg - targetTotalKg).coerceAtLeast(0f))
        }
        var remainingSide = (targetTotalKg - barKg) / 2f
        val plates = mutableListOf<Float>()
        for (plate in standardPlates) {
            while (remainingSide + 0.001f >= plate) {
                plates.add(plate)
                remainingSide -= plate
            }
        }
        val achieved = barKg + plates.sum() * 2f
        return PlateLoad(
            barKg = barKg,
            targetTotalKg = targetTotalKg,
            perSidePlates = plates,
            achievedTotalKg = achieved,
            remainderKg = (targetTotalKg - achieved).coerceAtLeast(0f),
        )
    }

    fun rolling7DayAverage(datesToWeights: List<Pair<LocalDate, Float?>>): Map<LocalDate, Float?> {
        val sorted = datesToWeights.sortedBy { it.first }
        val result = mutableMapOf<LocalDate, Float?>()
        for (i in sorted.indices) {
            val currentDate = sorted[i].first
            val windowStart = currentDate.minusDays(6)
            val valid = sorted.filter { !it.first.isBefore(windowStart) && !it.first.isAfter(currentDate) }
                .mapNotNull { it.second }
            result[currentDate] = if (valid.isEmpty()) null else valid.average().toFloat()
        }
        return result
    }
}

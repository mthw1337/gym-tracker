package com.example.mygymtracker.util

import com.example.mygymtracker.data.local.BodyMeasurementEntity
import com.example.mygymtracker.data.local.SetWithDate
import com.example.mygymtracker.data.preferences.UnitSystem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

data class ChartDataPoint(
    val label: String,
    val value: Float,
    val dateMillis: Long
)

enum class ExerciseMetric(val title: String, val unit: String) {
    MAX_WEIGHT("Maksymalny ciężar", "kg"),
    VOLUME("Objętość treningowa", "kg"),
    ESTIMATED_1RM("Szacowane 1RM", "kg");

    fun unitFor(unitSystem: UnitSystem): String = UnitConverter.weightUnit(unitSystem)
}

enum class BodyMetric(val title: String, val unit: String) {
    WEIGHT("Masa ciała", "kg"),
    THIGH("Obwód uda", "cm"),
    ABDOMEN("Obwód brzucha", "cm"),
    CHEST("Obwód klatki", "cm"),
    ARM("Obwód ramienia", "cm"),
    CALF("Obwód łydki", "cm"),
    GLUTES("Obwód pośladków", "cm");

    fun unitFor(unitSystem: UnitSystem): String =
        if (this == WEIGHT) UnitConverter.weightUnit(unitSystem) else UnitConverter.lengthUnit(unitSystem)
}

enum class WeightAggregation(val title: String) {
    DAILY("Wszystkie"),
    WEEKLY("Śr. tygodniowa"),
    MONTHLY("Śr. miesięczna")
}

object StatsCalculator {

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd.MM")
    private val monthFormatter = DateTimeFormatter.ofPattern("MM.yyyy")

    fun estimate1RM(weight: Double, reps: Int): Double {
        if (reps <= 1) return weight
        return weight * (1.0 + reps / 30.0)
    }

    fun buildExerciseChartPoints(
        sets: List<SetWithDate>,
        metric: ExerciseMetric,
        unitSystem: UnitSystem = UnitSystem.METRIC
    ): List<ChartDataPoint> {
        if (sets.isEmpty()) return emptyList()

        val bySession = sets.groupBy { it.sessionId }
        return bySession.values.map { sessionSets ->
            val first = sessionSets.first()
            val localDate = millisToLocalDate(first.dateMillis)
            val metricValueKg = when (metric) {
                ExerciseMetric.MAX_WEIGHT -> sessionSets.maxOf { it.weightKg }
                ExerciseMetric.VOLUME -> sessionSets.sumOf { it.weightKg * it.reps }
                ExerciseMetric.ESTIMATED_1RM -> sessionSets.maxOf { estimate1RM(it.weightKg, it.reps) }
            }
            val converted = UnitConverter.kgToDisplay(metricValueKg, unitSystem)
            ChartDataPoint(
                label = localDate.format(shortDateFormatter),
                value = converted.toFloat(),
                dateMillis = first.dateMillis
            )
        }.sortedBy { it.dateMillis }
    }

    fun buildBodyChartPoints(
        measurements: List<BodyMeasurementEntity>,
        metric: BodyMetric,
        aggregation: WeightAggregation,
        unitSystem: UnitSystem = UnitSystem.METRIC
    ): List<ChartDataPoint> {
        val raw = measurements.mapNotNull { m ->
            val baseVal = when (metric) {
                BodyMetric.WEIGHT -> m.weightKg
                BodyMetric.THIGH -> m.thighCm
                BodyMetric.ABDOMEN -> m.abdomenCm
                BodyMetric.CHEST -> m.chestCm
                BodyMetric.ARM -> m.armCm
                BodyMetric.CALF -> m.calfCm
                BodyMetric.GLUTES -> m.glutesCm
            }
            val converted = baseVal?.let {
                if (metric == BodyMetric.WEIGHT) {
                    UnitConverter.kgToDisplay(it, unitSystem)
                } else {
                    UnitConverter.cmToDisplay(it, unitSystem)
                }
            }
            if (converted != null) Triple(millisToLocalDate(m.dateMillis), m.dateMillis, converted) else null
        }.sortedBy { it.second }

        if (raw.isEmpty()) return emptyList()

        if (metric != BodyMetric.WEIGHT || aggregation == WeightAggregation.DAILY) {
            return raw.map { (date, millis, value) ->
                ChartDataPoint(
                    label = date.format(shortDateFormatter),
                    value = ((value * 10.0).roundToInt() / 10.0).toFloat(),
                    dateMillis = millis
                )
            }
        }

        return when (aggregation) {
            WeightAggregation.WEEKLY -> {
                val weekFields = WeekFields.of(Locale.getDefault())
                raw.groupBy { (date, _, _) ->
                    val year = date.get(weekFields.weekBasedYear())
                    val week = date.get(weekFields.weekOfWeekBasedYear())
                    year to week
                }.map { (yearWeek, entries) ->
                    val avg = entries.map { it.third }.average()
                    ChartDataPoint(
                        label = "T${yearWeek.second}",
                        value = ((avg * 10.0).roundToInt() / 10.0).toFloat(),
                        dateMillis = entries.last().second
                    )
                }
            }
            WeightAggregation.MONTHLY -> {
                raw.groupBy { (date, _, _) ->
                    date.year to date.monthValue
                }.map { (_, entries) ->
                    val avg = entries.map { it.third }.average()
                    val sampleDate = entries.first().first
                    ChartDataPoint(
                        label = sampleDate.format(monthFormatter),
                        value = ((avg * 10.0).roundToInt() / 10.0).toFloat(),
                        dateMillis = entries.last().second
                    )
                }
            }
            else -> emptyList()
        }
    }

    fun calculateRecentWeightAverage(
        measurements: List<BodyMeasurementEntity>,
        days: Long,
        unitSystem: UnitSystem = UnitSystem.METRIC
    ): Double? {
        val cutoff = LocalDate.now().minusDays(days)
        val valid = measurements.mapNotNull { m ->
            val w = m.weightKg ?: return@mapNotNull null
            val date = millisToLocalDate(m.dateMillis)
            if (!date.isBefore(cutoff)) UnitConverter.kgToDisplay(w, unitSystem) else null
        }
        return if (valid.isEmpty()) null else (valid.average() * 10.0).roundToInt() / 10.0
    }

    fun millisToLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    }
}
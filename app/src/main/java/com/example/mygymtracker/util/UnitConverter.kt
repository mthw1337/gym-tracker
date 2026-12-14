package com.example.mygymtracker.util

import com.example.mygymtracker.data.preferences.UnitSystem
import java.util.Locale
import kotlin.math.roundToInt

object UnitConverter {
    private const val KG_TO_LBS = 2.2046226218
    private const val CM_TO_IN = 0.3937007874

    fun weightUnit(unitSystem: UnitSystem): String =
        if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"

    fun lengthUnit(unitSystem: UnitSystem): String =
        if (unitSystem == UnitSystem.METRIC) "cm" else "in"

    fun kgToDisplay(kg: Double, unitSystem: UnitSystem): Double {
        val raw = if (unitSystem == UnitSystem.METRIC) kg else kg * KG_TO_LBS
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun cmToDisplay(cm: Double, unitSystem: UnitSystem): Double {
        val raw = if (unitSystem == UnitSystem.METRIC) cm else cm * CM_TO_IN
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun formatWeightNumber(kg: Double, unitSystem: UnitSystem): String {
        val v = kgToDisplay(kg, unitSystem)
        return v.toString().removeSuffix(".0")
    }

    fun formatWeightWithUnit(kg: Double, unitSystem: UnitSystem): String {
        return "${formatWeightNumber(kg, unitSystem)} ${weightUnit(unitSystem)}"
    }

    fun formatLengthNumber(cm: Double, unitSystem: UnitSystem): String {
        val v = cmToDisplay(cm, unitSystem)
        return v.toString().removeSuffix(".0")
    }

    fun formatLengthWithUnit(cm: Double, unitSystem: UnitSystem): String {
        return "${formatLengthNumber(cm, unitSystem)} ${lengthUnit(unitSystem)}"
    }

    /**
     * Parsuje wpisaną wartość w wybranym systemie i zwraca pełną precyzję w kilogramach (do zapisu w bazie).
     */
    fun parseWeightToKg(rawInput: String, unitSystem: UnitSystem): Double? {
        val value = rawInput.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return if (unitSystem == UnitSystem.METRIC) value else value / KG_TO_LBS
    }

    /**
     * Parsuje wpisaną wartość w wybranym systemie i zwraca pełną precyzję w centymetrach (do zapisu w bazie).
     */
    fun parseLengthToCm(rawInput: String, unitSystem: UnitSystem): Double? {
        val value = rawInput.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return if (unitSystem == UnitSystem.METRIC) value else value / CM_TO_IN
    }

    fun formatChartStat(value: Float, unit: String): String {
        return String.format(Locale.US, "%.1f %s", value, unit)
    }
}
package com.example.mygymtracker.util

import com.example.mygymtracker.data.preferences.UnitSystem
import java.util.Locale

object UnitConverter {
    private const val KG_TO_LBS = 2.2046226218
    private const val CM_TO_IN = 0.3937007874

    fun weightUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "kg"
        UnitSystem.IMPERIAL -> "lbs"
    }

    fun lengthUnit(unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "cm"
        UnitSystem.IMPERIAL -> "in"
    }

    /**
     * Przepuszcza wyłącznie cyfry oraz maksymalnie jeden separator dziesiętny (. lub ,)
     * i maksymalnie 2 cyfry po separatorze. Blokuje minusy, litery i wielokrotne kropki.
     */
    fun sanitizeDecimalInput(raw: String, maxDecimals: Int = 2): String {
        val sb = StringBuilder()
        var hasSeparator = false
        var decimalsCount = 0

        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    if (hasSeparator) {
                        if (decimalsCount < maxDecimals) {
                            sb.append(ch)
                            decimalsCount++
                        }
                    } else {
                        sb.append(ch)
                    }
                }
                (ch == '.' || ch == ',') && !hasSeparator -> {
                    if (sb.isEmpty()) {
                        sb.append('0')
                    }
                    sb.append(ch)
                    hasSeparator = true
                }
            }
        }
        return sb.toString()
    }

    /**
     * Przepuszcza wyłącznie liczby całkowite dodatnie (cyfry 0-9).
     */
    fun sanitizeIntegerInput(raw: String, maxLength: Int = 4): String {
        return raw.filter { it.isDigit() }.take(maxLength)
    }

    fun kgToDisplay(kg: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.METRIC -> kg
        UnitSystem.IMPERIAL -> kg * KG_TO_LBS
    }

    fun displayToKg(value: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.METRIC -> value
        UnitSystem.IMPERIAL -> value / KG_TO_LBS
    }

    fun cmToDisplay(cm: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.METRIC -> cm
        UnitSystem.IMPERIAL -> cm * CM_TO_IN
    }

    fun displayToCm(value: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.METRIC -> value
        UnitSystem.IMPERIAL -> value / CM_TO_IN
    }

    fun formatWeightNumber(kg: Double, unitSystem: UnitSystem): String {
        val v = kgToDisplay(kg, unitSystem)
        return if (v % 1.0 == 0.0) {
            v.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", v)
        }
    }

    fun formatWeightWithUnit(kg: Double, unitSystem: UnitSystem): String {
        return "${formatWeightNumber(kg, unitSystem)} ${weightUnit(unitSystem)}"
    }

    fun formatLengthNumber(cm: Double, unitSystem: UnitSystem): String {
        val v = cmToDisplay(cm, unitSystem)
        return if (v % 1.0 == 0.0) {
            v.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", v)
        }
    }

    fun formatLengthWithUnit(cm: Double, unitSystem: UnitSystem): String {
        return "${formatLengthNumber(cm, unitSystem)} ${lengthUnit(unitSystem)}"
    }

    fun parseWeightToKg(input: String, unitSystem: UnitSystem): Double? {
        val normalized = input.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == ".") return null
        val parsed = normalized.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed <= 0.0) return null
        return displayToKg(parsed, unitSystem)
    }

    fun parseLengthToCm(input: String, unitSystem: UnitSystem): Double? {
        val normalized = input.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == ".") return null
        val parsed = normalized.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed <= 0.0) return null
        return displayToCm(parsed, unitSystem)
    }

    fun parsePositiveReps(input: String): Int? {
        val parsed = input.trim().toIntOrNull() ?: return null
        return if (parsed > 0) parsed else null
    }
}
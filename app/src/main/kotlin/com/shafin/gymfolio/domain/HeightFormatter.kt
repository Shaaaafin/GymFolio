package com.shafin.gymfolio.domain

import com.shafin.gymfolio.data.prefs.HeightUnit
import kotlin.math.roundToInt

data class FeetInches(val feet: Int, val inches: Int)

/** Converts between canonical centimeter storage and optional ft/in display. */
object HeightFormatter {

    fun cmToFtIn(cm: Double): FeetInches {
        val totalIn = (cm / 2.54).roundToInt().coerceAtLeast(0)
        return FeetInches(feet = totalIn / 12, inches = totalIn % 12)
    }

    fun ftInToCm(feet: Int, inches: Double): Double {
        val raw = (feet.coerceAtLeast(0) * 12.0 + inches.coerceAtLeast(0.0)) * 2.54
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun formatHeight(cm: Double?, unit: HeightUnit): String {
        if (cm == null || cm <= 0.0 || !cm.isFinite()) return "—"
        return when (unit) {
            HeightUnit.CM -> {
                val r = (cm * 10.0).roundToInt() / 10.0
                if (r % 1.0 == 0.0) "${r.toInt()} cm" else "$r cm"
            }
            HeightUnit.FT -> {
                val fi = cmToFtIn(cm)
                "${fi.feet}'${fi.inches}\""
            }
        }
    }
}

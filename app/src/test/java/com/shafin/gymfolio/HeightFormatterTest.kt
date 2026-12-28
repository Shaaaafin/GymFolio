package com.shafin.gymfolio

import com.shafin.gymfolio.data.prefs.HeightUnit
import com.shafin.gymfolio.domain.HeightFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class HeightFormatterTest {

    @Test
    fun convertsCmToFeetAndInches() {
        val fi = HeightFormatter.cmToFtIn(178.0)
        assertEquals(5, fi.feet)
        assertEquals(10, fi.inches)
    }

    @Test
    fun convertsFeetAndInchesToCm() {
        val cm = HeightFormatter.ftInToCm(5, 10.0)
        assertEquals(177.8, cm, 0.1)
    }

    @Test
    fun formatsBySelectedUnit() {
        assertEquals("178 cm", HeightFormatter.formatHeight(178.0, HeightUnit.CM))
        assertEquals("5'10\"", HeightFormatter.formatHeight(178.0, HeightUnit.FT))
        assertEquals("—", HeightFormatter.formatHeight(null, HeightUnit.FT))
    }
}

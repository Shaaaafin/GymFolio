package com.shafin.gymfolio

import com.shafin.gymfolio.domain.RotationQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RotationQueueTest {

    private val days = listOf("d1" to "Upper A", "d2" to "Lower A", "d3" to "Pull SA", "d4" to "Push", "d5" to "Lower B")

    @Test
    fun startsAtFirstWhenNoPreviousDay() {
        val next = RotationQueue.computeNextDay(days, null) { it.first }
        assertEquals("d1", next.day?.first)
        assertEquals(0, next.index)
        assertNull(next.prevDay)
    }

    @Test
    fun advancesSequentiallyAndWrapsAround() {
        val afterLowerA = RotationQueue.computeNextDay(days, "d2") { it.first }
        assertEquals("d3", afterLowerA.day?.first)
        assertEquals(2, afterLowerA.index)
        assertEquals("d2", afterLowerA.prevDay?.first)

        val afterLast = RotationQueue.computeNextDay(days, "d5") { it.first }
        assertEquals("d1", afterLast.day?.first)
        assertEquals(0, afterLast.index)
        assertEquals("d5", afterLast.prevDay?.first)
    }

    @Test
    fun handlesEmptyListAndUnknownLastId() {
        val empty = RotationQueue.computeNextDay(emptyList<Pair<String, String>>(), "d1") { it.first }
        assertNull(empty.day)
        assertEquals(0, empty.index)

        val unknown = RotationQueue.computeNextDay(days, "missing") { it.first }
        assertEquals("d1", unknown.day?.first)
        assertNull(unknown.prevDay)
    }
}

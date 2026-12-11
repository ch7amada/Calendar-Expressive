package org.fossify.calendar.compose.screens.main

import org.joda.time.DateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitMonthSelectionTest {
    private val today = DateTime.parse("2026-12-11T12:00:00Z")

    @Test
    fun keepsSelectionInVisibleMonth() {
        assertEquals("20261215", splitMonthDayCode(today.withDayOfMonth(1), "20261215", today))
    }

    @Test
    fun usesFirstDayWhenPagingAcrossYearBoundary() {
        val january = today.plusMonths(1).withDayOfMonth(1)

        assertEquals("20270101", splitMonthDayCode(january, "20261215", today))
        assertEquals("20271201", splitMonthDayCode(today.plusYears(1), "20261215", today))
    }

    @Test
    fun usesTodayWhenCurrentMonthHasNoSelection() {
        assertEquals("20261211", splitMonthDayCode(today.withDayOfMonth(1), "20270105", today))
    }
}

package com.example

import com.example.data.util.CalendarUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun calendarDaysAndStatusCycle_isCorrect() {
        assertEquals(31, CalendarUtils.getDaysInMonth(2026, 0))
        assertEquals(28, CalendarUtils.getDaysInMonth(2026, 1))
        assertEquals("H", CalendarUtils.nextStatus(""))
        assertEquals("S", CalendarUtils.nextStatus("H"))
        assertEquals("I", CalendarUtils.nextStatus("S"))
        assertEquals("A", CalendarUtils.nextStatus("I"))
        assertEquals("", CalendarUtils.nextStatus("A"))
    }
}

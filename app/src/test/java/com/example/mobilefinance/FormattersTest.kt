package com.example.mobilefinance

import com.example.mobilefinance.util.DAY_MILLIS
import com.example.mobilefinance.util.formatMonthYear
import com.example.mobilefinance.util.formatShortDate
import com.example.mobilefinance.util.formatSignedMoney
import com.example.mobilefinance.util.formatTime
import com.example.mobilefinance.util.startOfDay
import com.example.mobilefinance.util.startOfMonth
import com.example.mobilefinance.util.startOfYear
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/**
 * Pure-logic JUnit tests for the money/date formatting helpers in [com.example.mobilefinance.util].
 * No Android framework, no mocks: the functions run on real [Calendar]/[java.text.SimpleDateFormat].
 *
 * Both the input millis and the formatters use the default time zone, so the rendered
 * strings are deterministic on any machine.
 */
class FormattersTest {

    private fun millisAt(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        ms: Int = 0
    ): Long = Calendar.getInstance().apply {
        set(year, month, day, hour, minute, second)
        set(Calendar.MILLISECOND, ms)
    }.timeInMillis

    private fun field(millis: Long, f: Int): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(f)

    @Test
    fun formatSignedMoney_formatsPositiveWithPlusAndGrouping() {
        assertEquals("+$3,200.00", formatSignedMoney(3200.0))
    }

    @Test
    fun formatSignedMoney_formatsNegativeWithMinus() {
        assertEquals("-$84.20", formatSignedMoney(-84.2))
    }

    @Test
    fun formatSignedMoney_treatsZeroAsPositive() {
        assertEquals("+$0.00", formatSignedMoney(0.0))
    }

    @Test
    fun startOfDay_zeroesOutTimeOfDayButKeepsTheDate() {
        val input = millisAt(2026, Calendar.OCTOBER, 23, 14, 40, 30, 500)
        val result = startOfDay(input)
        assertEquals(0, field(result, Calendar.HOUR_OF_DAY))
        assertEquals(0, field(result, Calendar.MINUTE))
        assertEquals(0, field(result, Calendar.SECOND))
        assertEquals(0, field(result, Calendar.MILLISECOND))
        assertEquals(23, field(result, Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.OCTOBER, field(result, Calendar.MONTH))
    }

    @Test
    fun startOfMonth_movesToFirstDayAtMidnight() {
        val input = millisAt(2026, Calendar.OCTOBER, 23, 14, 40)
        val result = startOfMonth(input)
        assertEquals(1, field(result, Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.OCTOBER, field(result, Calendar.MONTH))
        assertEquals(0, field(result, Calendar.HOUR_OF_DAY))
    }

    @Test
    fun startOfYear_movesToJanuaryFirstAtMidnight() {
        val input = millisAt(2026, Calendar.OCTOBER, 23, 14, 40)
        val result = startOfYear(input)
        assertEquals(Calendar.JANUARY, field(result, Calendar.MONTH))
        assertEquals(1, field(result, Calendar.DAY_OF_MONTH))
        assertEquals(2026, field(result, Calendar.YEAR))
        assertEquals(0, field(result, Calendar.HOUR_OF_DAY))
    }

    @Test
    fun formatTime_rendersTwelveHourClock() {
        assertEquals("2:40 PM", formatTime(millisAt(2026, Calendar.OCTOBER, 23, 14, 40)))
    }

    @Test
    fun formatShortDate_rendersAbbreviatedMonthAndDay() {
        assertEquals("Oct 23", formatShortDate(millisAt(2026, Calendar.OCTOBER, 23, 14, 40)))
    }

    @Test
    fun formatMonthYear_rendersFullMonthAndYear() {
        assertEquals("October 2026", formatMonthYear(millisAt(2026, Calendar.OCTOBER, 23, 14, 40)))
    }

    @Test
    fun dayMillis_equalsTwentyFourHours() {
        assertEquals(24 * 60 * 60 * 1000L, DAY_MILLIS)
    }
}

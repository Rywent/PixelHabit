package com.rywent.pixelhabit

import com.rywent.pixelhabit.notifications.motivation.MotivationTimeSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

class MotivationTimeSlotTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private val day = LocalDate.of(2026, 12, 6)

    @Test
    fun schedulesMorningAndEveningIndependently() {
        val afterMorning = day.atTime(10, 0).atZone(zone)
        assertEquals(day.plusDays(1).atTime(9, 0).atZone(zone), MotivationTimeSlot.Morning.nextAfter(afterMorning))
        assertEquals(day.atTime(19, 0).atZone(zone), MotivationTimeSlot.Evening.nextAfter(afterMorning))
    }

    @Test
    fun deliveryAtTheScheduledTimeSchedulesTomorrow() {
        val now = day.atTime(19, 0).atZone(zone)
        assertEquals(day.plusDays(1).atTime(19, 0).atZone(zone), MotivationTimeSlot.Evening.nextAfter(now))
    }

    @Test
    fun nextReminderKeepsLocalTimeAcrossDaylightSaving() {
        val beforeChange = LocalDate.of(2026, 3, 28).atTime(9, 0).atZone(ZoneId.of("Europe/Berlin"))
        val next = MotivationTimeSlot.Morning.nextAfter(beforeChange)
        assertEquals(9, next.hour)
        assertEquals(23, Duration.between(beforeChange, next).toHours())
    }

    @Test
    fun doesNotPostYesterdayOrBeforeTheSlot() {
        val now = day.atTime(10, 0).atZone(zone)
        assertTrue(MotivationTimeSlot.Morning.isDue(day.toString(), now))
        assertFalse(MotivationTimeSlot.Morning.isDue(day.minusDays(1).toString(), now))
        assertFalse(MotivationTimeSlot.Evening.isDue(day.toString(), now))
    }
}

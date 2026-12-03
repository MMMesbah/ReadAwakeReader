package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2SchedulerTest {

    @Test
    fun `first medium review sets 1 repetition and 1 day interval`() {
        val today = 20_000L
        val res = Sm2Scheduler.schedule(
            repetitions = 0,
            intervalDays = 0,
            easeFactor = 2.5f,
            rating = RecallRating.MEDIUM,
            todayEpochDay = today
        )

        assertEquals(1, res.repetitions)
        assertEquals(1, res.intervalDays)
        assertEquals(2.5f, res.easeFactor, 0.001f)
        assertEquals(today + 1L, res.nextReviewEpochDay)
    }

    @Test
    fun `second medium review sets 2 repetitions and 6 day interval`() {
        val today = 20_001L
        val res = Sm2Scheduler.schedule(
            repetitions = 1,
            intervalDays = 1,
            easeFactor = 2.5f,
            rating = RecallRating.MEDIUM,
            todayEpochDay = today
        )

        assertEquals(2, res.repetitions)
        assertEquals(6, res.intervalDays)
        assertEquals(today + 6L, res.nextReviewEpochDay)
    }

    @Test
    fun `third easy review grows interval and increases ease factor`() {
        val today = 20_007L
        val res = Sm2Scheduler.schedule(
            repetitions = 2,
            intervalDays = 6,
            easeFactor = 2.5f,
            rating = RecallRating.EASY,
            todayEpochDay = today
        )

        assertEquals(3, res.repetitions)
        assertTrue(res.easeFactor > 2.5f)
        assertTrue(res.intervalDays >= 15)
        assertEquals(today + res.intervalDays.toLong(), res.nextReviewEpochDay)
    }

    @Test
    fun `difficult rating resets repetitions and reduces ease factor with 1_3 floor`() {
        val today = 20_010L
        val firstFail = Sm2Scheduler.schedule(
            repetitions = 4,
            intervalDays = 30,
            easeFactor = 2.5f,
            rating = RecallRating.DIFFICULT,
            todayEpochDay = today
        )

        assertEquals(0, firstFail.repetitions)
        assertEquals(1, firstFail.intervalDays)
        assertEquals(today + 1L, firstFail.nextReviewEpochDay)
        assertTrue(firstFail.easeFactor < 2.5f)

        var ef = 1.4f
        repeat(10) {
            val repeatedFail = Sm2Scheduler.schedule(
                repetitions = 1,
                intervalDays = 1,
                easeFactor = ef,
                rating = RecallRating.DIFFICULT,
                todayEpochDay = today
            )
            ef = repeatedFail.easeFactor
        }
        assertEquals(1.3f, ef, 0.0001f)
    }

    @Test
    fun `formatIntervalPreview produces compact human strings`() {
        assertEquals("Today", Sm2Scheduler.formatIntervalPreview(0))
        assertEquals("1 day", Sm2Scheduler.formatIntervalPreview(1))
        assertEquals("6 days", Sm2Scheduler.formatIntervalPreview(6))
        assertEquals("1 mo", Sm2Scheduler.formatIntervalPreview(30))
        assertEquals("3 mos", Sm2Scheduler.formatIntervalPreview(90))
    }
}

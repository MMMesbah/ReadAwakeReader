package com.readawake.reader.domain

import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.ReadingSessionEntity
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingStatisticsCalculatorTest {

    private val today = 20_500L

    @Test
    fun calculatesTodayTotalStreakAnd7DayBuckets() {
        val sessions = listOf(
            ReadingSessionEntity(1L, 1L, today, 600L, 5, 100L),
            ReadingSessionEntity(2L, 1L, today, 300L, 3, 200L),
            ReadingSessionEntity(3L, 2L, today - 1, 1200L, 10, 300L),
            ReadingSessionEntity(4L, 2L, today - 2, 900L, 8, 400L),
            ReadingSessionEntity(5L, 1L, today - 4, 1500L, 12, 500L)
        )

        val books = listOf(
            BookEntity(1L, "Book A", "", "uri://1", BookFormat.EPUB, 10, 4, 45f, lastOpenedAt = 100L),
            BookEntity(2L, "Book B", "", "uri://2", BookFormat.PDF, 20, 19, 100f, lastOpenedAt = 200L),
            BookEntity(3L, "Book C", "", "uri://3", BookFormat.TXT, 5, 0, 0f, lastOpenedAt = null)
        )

        val summary = ReadingStatisticsCalculator.calculate(
            sessions = sessions,
            books = books,
            todayEpochDay = today,
            locale = Locale.US
        )

        assertEquals(900L, summary.todaySeconds)
        assertEquals(4500L, summary.totalSeconds)
        assertEquals(3, summary.currentStreakDays)
        assertEquals(1, summary.booksInProgressCount)
        assertEquals(1, summary.booksCompletedCount)
        assertEquals(7, summary.last7Days.size)
        assertEquals(today - 6, summary.last7Days.first().epochDay)
        assertEquals(today, summary.last7Days.last().epochDay)
        assertEquals(15f, summary.last7Days.last().minutes, 0.01f)
    }

    @Test
    fun calculatesDailyAndWeeklyReadingGoalsAccurately() {
        // 2026-12-03 is a Thursday -> Monday is 2026-11-30
        val thursday = LocalDate.of(2026, 12, 3).toEpochDay()
        val monday = LocalDate.of(2026, 11, 30).toEpochDay()
        val tuesday = LocalDate.of(2026, 12, 1).toEpochDay()
        val previousWeekSunday = LocalDate.of(2026, 11, 29).toEpochDay()

        val sessions = listOf(
            ReadingSessionEntity(1L, 1L, thursday, 18 * 60L, 6, 100L),
            ReadingSessionEntity(2L, 1L, monday, 900L, 4, 200L),
            ReadingSessionEntity(3L, 1L, tuesday, 600L, 2, 300L),
            // Previous week's Sunday should NOT count toward this week's days
            ReadingSessionEntity(4L, 1L, previousWeekSunday, 1800L, 10, 400L)
        )

        val partial = ReadingStatisticsCalculator.calculateGoals(
            sessions = sessions,
            dailyGoalMinutes = 30,
            weeklyGoalDays = 5,
            todayEpochDay = thursday
        )
        assertEquals(18, partial.todayMinutes)
        assertEquals(30, partial.dailyGoalMinutes)
        assertEquals(0.6f, partial.dailyProgressFraction, 0.01f)
        assertFalse(partial.isDailyGoalReached)
        assertEquals(3, partial.activeDaysThisWeek)
        assertEquals(5, partial.weeklyGoalDays)
        assertEquals(0.6f, partial.weeklyProgressFraction, 0.01f)
        assertFalse(partial.isWeeklyGoalReached)

        val reached = ReadingStatisticsCalculator.calculateGoals(
            sessions = sessions + ReadingSessionEntity(5L, 1L, thursday, 12 * 60L, 5, 500L),
            dailyGoalMinutes = 30,
            weeklyGoalDays = 3,
            todayEpochDay = thursday
        )
        assertEquals(30, reached.todayMinutes)
        assertEquals(1.0f, reached.dailyProgressFraction, 0.001f)
        assertTrue(reached.isDailyGoalReached)
        assertTrue(reached.isWeeklyGoalReached)
    }

    @Test
    fun streakRemainsAliveWhenYesterdayHasReadingAndTodayNotYetStarted() {
        val secondsByDay = mapOf(
            (today - 1) to 420L,
            (today - 2) to 300L
        )
        assertEquals(2, ReadingStatisticsCalculator.calculateStreak(secondsByDay, today))
    }

    @Test
    fun streakIsZeroWhenNeitherTodayNorYesterdayHasReading() {
        val secondsByDay = mapOf((today - 2) to 800L)
        assertEquals(0, ReadingStatisticsCalculator.calculateStreak(secondsByDay, today))
        assertEquals(0, ReadingStatisticsCalculator.calculateStreak(emptyMap(), today))
    }

    @Test
    fun formatDurationHandlesSecondsMinutesAndHours() {
        assertEquals("0m", ReadingStatisticsCalculator.formatDuration(0L))
        assertEquals("45s", ReadingStatisticsCalculator.formatDuration(45L))
        assertEquals("14m", ReadingStatisticsCalculator.formatDuration(840L))
        assertEquals("2h", ReadingStatisticsCalculator.formatDuration(7200L))
        assertEquals("1h 15m", ReadingStatisticsCalculator.formatDuration(4500L))
    }
}

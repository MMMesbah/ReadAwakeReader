package com.readawake.reader.domain

import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.ReadingSessionEntity
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class DailyReadingStat(
    val epochDay: Long,
    val dayLabel: String,
    val durationSeconds: Long
) {
    val minutes: Float
        get() = durationSeconds / 60f
}

data class ReadingStatisticsSummary(
    val todaySeconds: Long,
    val totalSeconds: Long,
    val currentStreakDays: Int,
    val booksInProgressCount: Int,
    val booksCompletedCount: Int,
    val last7Days: List<DailyReadingStat>
)

object ReadingStatisticsCalculator {

    private const val COMPLETED_THRESHOLD_PERCENT = 99.5f

    fun calculate(
        sessions: List<ReadingSessionEntity>,
        books: List<BookEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        locale: Locale = Locale.getDefault()
    ): ReadingStatisticsSummary {
        val secondsByDay = HashMap<Long, Long>()
        var totalSeconds = 0L

        for (session in sessions) {
            val duration = session.durationSeconds.coerceAtLeast(0L)
            if (duration > 0L) {
                totalSeconds += duration
                secondsByDay[session.dateEpochDay] =
                    (secondsByDay[session.dateEpochDay] ?: 0L) + duration
            }
        }

        val todaySeconds = secondsByDay[todayEpochDay] ?: 0L
        val streak = calculateStreak(secondsByDay, todayEpochDay)

        val last7Days = (6 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val date = LocalDate.ofEpochDay(day)
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            DailyReadingStat(
                epochDay = day,
                dayLabel = label,
                durationSeconds = secondsByDay[day] ?: 0L
            )
        }

        val completed = books.count { it.progressPercent >= COMPLETED_THRESHOLD_PERCENT }
        val inProgress = books.count {
            it.progressPercent < COMPLETED_THRESHOLD_PERCENT &&
                (it.progressPercent > 0f || it.lastOpenedAt != null)
        }

        return ReadingStatisticsSummary(
            todaySeconds = todaySeconds,
            totalSeconds = totalSeconds,
            currentStreakDays = streak,
            booksInProgressCount = inProgress,
            booksCompletedCount = completed,
            last7Days = last7Days
        )
    }

    fun calculateStreak(
        secondsByDay: Map<Long, Long>,
        todayEpochDay: Long
    ): Int {
        val startDay = when {
            (secondsByDay[todayEpochDay] ?: 0L) > 0L -> todayEpochDay
            (secondsByDay[todayEpochDay - 1] ?: 0L) > 0L -> todayEpochDay - 1
            else -> return 0
        }

        var streak = 0
        var cursor = startDay
        while ((secondsByDay[cursor] ?: 0L) > 0L) {
            streak++
            cursor--
        }
        return streak
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        if (safe == 0L) return "0m"
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            minutes > 0L -> "${minutes}m"
            else -> "${seconds}s"
        }
    }
}

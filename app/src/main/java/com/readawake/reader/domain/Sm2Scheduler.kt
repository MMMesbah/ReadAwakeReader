package com.readawake.reader.domain

import kotlin.math.roundToInt

enum class RecallRating(val label: String, val quality: Int) {
    DIFFICULT("Difficult", 2),
    MEDIUM("Medium", 4),
    EASY("Easy", 5)
}

data class Sm2Result(
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Float,
    val nextReviewEpochDay: Long
)

object Sm2Scheduler {

    private const val MIN_EASE_FACTOR = 1.3f

    fun schedule(
        repetitions: Int,
        intervalDays: Int,
        easeFactor: Float,
        rating: RecallRating,
        todayEpochDay: Long
    ): Sm2Result {
        val q = rating.quality
        val safeEf = easeFactor.coerceAtLeast(MIN_EASE_FACTOR)
        val efDelta = 0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)
        val updatedEf = (safeEf + efDelta).coerceAtLeast(MIN_EASE_FACTOR)

        val (newReps, newInterval) = if (q < 3) {
            0 to 1
        } else {
            val nextReps = repetitions.coerceAtLeast(0) + 1
            val nextInterval = when (nextReps) {
                1 -> 1
                2 -> 6
                else -> (intervalDays.coerceAtLeast(1) * updatedEf).roundToInt().coerceAtLeast(1)
            }
            nextReps to nextInterval
        }

        return Sm2Result(
            repetitions = newReps,
            intervalDays = newInterval,
            easeFactor = updatedEf,
            nextReviewEpochDay = todayEpochDay + newInterval.toLong()
        )
    }

    fun formatIntervalPreview(days: Int): String = when {
        days <= 0 -> "Today"
        days == 1 -> "1 day"
        days < 30 -> "$days days"
        else -> {
            val months = (days / 30f).roundToInt().coerceAtLeast(1)
            if (months == 1) "1 mo" else "$months mos"
        }
    }
}

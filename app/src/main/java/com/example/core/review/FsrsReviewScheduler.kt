package com.example.core.review

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Lightweight, deterministic FSRS-inspired spaced repetition scheduler.
 * Tracks memory stability (days until 90% retrievability) and difficulty [1.0..10.0]
 * across 4 learner ratings: AGAIN(1), HARD(2), GOOD(3), EASY(4).
 */
object FsrsReviewScheduler {

    const val DAY_MILLIS = 86_400_000L

    enum class Rating(val grade: Int, val key: String) {
        AGAIN(1, "again"),
        HARD(2, "hard"),
        GOOD(3, "good"),
        EASY(4, "easy"),
    }

    data class MemoryState(
        val stability: Double,
        val difficulty: Double,
        val intervalDays: Int,
        val reps: Int,
        val lapses: Int,
    )

    data class ScheduleOutcome(
        val nextState: MemoryState,
        val dueAtMillis: Long,
        val intervalDays: Int,
    )

    private fun initialStability(rating: Rating): Double = when (rating) {
        Rating.AGAIN -> 0.5
        Rating.HARD -> 1.2
        Rating.GOOD -> 2.8
        Rating.EASY -> 6.0
    }

    private fun initialDifficulty(rating: Rating): Double = when (rating) {
        Rating.AGAIN -> 7.2
        Rating.HARD -> 6.0
        Rating.GOOD -> 5.0
        Rating.EASY -> 3.6
    }

    fun schedule(
        current: MemoryState?,
        rating: Rating,
        nowMillis: Long = System.currentTimeMillis(),
    ): ScheduleOutcome {
        val nextDifficulty: Double
        val nextStability: Double
        val nextReps: Int
        val nextLapses: Int

        if (current == null || current.reps == 0) {
            nextStability = initialStability(rating)
            nextDifficulty = initialDifficulty(rating)
            nextReps = if (rating == Rating.AGAIN) 1 else 1
            nextLapses = if (rating == Rating.AGAIN) 1 else 0
        } else {
            // Adjust difficulty bounded to [1, 10]
            val deltaD = when (rating) {
                Rating.AGAIN -> 1.2
                Rating.HARD -> 0.4
                Rating.GOOD -> -0.15
                Rating.EASY -> -0.7
            }
            nextDifficulty = (current.difficulty + deltaD).coerceIn(1.0, 10.0)

            nextStability = when (rating) {
                Rating.AGAIN -> max(0.5, current.stability * 0.4)
                Rating.HARD -> current.stability * (1.2 + (10.0 - nextDifficulty) * 0.04)
                Rating.GOOD -> current.stability * (1.9 + (10.0 - nextDifficulty) * 0.12)
                Rating.EASY -> current.stability * (2.8 + (10.0 - nextDifficulty) * 0.16)
            }.coerceAtMost(180.0)

            nextReps = current.reps + 1
            nextLapses = if (rating == Rating.AGAIN) current.lapses + 1 else current.lapses
        }

        // Convert stability to whole days for next review
        val intervalDays = when (rating) {
            Rating.AGAIN -> 0 // Re-review same day
            Rating.HARD -> max(1, (nextStability * 0.85).roundToInt())
            Rating.GOOD -> max(1, nextStability.roundToInt())
            Rating.EASY -> max(3, (nextStability * 1.2).roundToInt())
        }

        val dueOffset = if (intervalDays == 0) {
            4 * 3_600_000L // 4 hours later if forgotten
        } else {
            intervalDays * DAY_MILLIS
        }

        return ScheduleOutcome(
            nextState = MemoryState(
                stability = nextStability,
                difficulty = nextDifficulty,
                intervalDays = intervalDays,
                reps = nextReps,
                lapses = nextLapses,
            ),
            dueAtMillis = nowMillis + dueOffset,
            intervalDays = intervalDays,
        )
    }

    /**
     * Retrievability estimate R(t) = (1 + t / (9 * S))^(-1) in [0..1]
     */
    fun retrievability(stability: Double, elapsedDays: Double): Double {
        if (stability <= 0.0) return 0.0
        return (1.0 + elapsedDays / (9.0 * stability)).pow(-1.0).coerceIn(0.0, 1.0)
    }
}

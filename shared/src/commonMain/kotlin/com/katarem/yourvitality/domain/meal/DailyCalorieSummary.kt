package com.katarem.yourvitality.domain.meal

import com.katarem.yourvitality.domain.profile.AgeCalculator
import com.katarem.yourvitality.domain.profile.CalorieTargetCalculator
import com.katarem.yourvitality.domain.profile.UserProfile
import kotlinx.datetime.LocalDate

/**
 * Calories consumed on a day against the profile's daily target. Without a profile [targetKcal] and
 * [remainingKcal] are `null`; [remainingKcal] is negative when the target was exceeded.
 */
data class DailyCalorieSummary(
    val consumedKcal: Int,
    val targetKcal: Int?,
    val remainingKcal: Int?,
) {
    companion object {
        /** Past days use the current profile, with the age it gives on that [date] (no target history is kept). */
        fun of(
            entries: List<MealEntry>,
            profile: UserProfile?,
            date: LocalDate,
        ): DailyCalorieSummary {
            val consumed = entries.sumOf { it.kcal }
            val target =
                profile?.let {
                    CalorieTargetCalculator.dailyTarget(it, AgeCalculator.ageInYears(it.birthDate, date)).kcal
                }
            return DailyCalorieSummary(
                consumedKcal = consumed,
                targetKcal = target,
                remainingKcal = target?.let { it - consumed },
            )
        }
    }
}

package com.katarem.yourvitality.domain.meal

import com.katarem.yourvitality.domain.activity.ActivityEnergy
import com.katarem.yourvitality.domain.activity.DailyActivity
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.AgeCalculator
import com.katarem.yourvitality.domain.profile.CalorieTargetCalculator
import com.katarem.yourvitality.domain.profile.UserProfile
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

/**
 * Calories consumed on a day against the profile's daily target. Without a profile [targetKcal] and
 * [remainingKcal] are `null`; [remainingKcal] is negative when the target was exceeded.
 *
 * While activity is measured, [activityBreakdown] tells how the target was built; otherwise it is `null` and the
 * target comes from the profile's activity level alone.
 */
data class DailyCalorieSummary(
    val consumedKcal: Int,
    val targetKcal: Int?,
    val remainingKcal: Int?,
    val activityBreakdown: ActivityBreakdown? = null,
) {
    /** [targetKcal] = [baseKcal] (sedentary target, floored) + [activityKcal] (walking and strength training). */
    data class ActivityBreakdown(
        val baseKcal: Int,
        val activityKcal: Int,
        val steps: Int,
    )

    companion object {
        /**
         * Past days use the current profile, with the age it gives on that [date] (no target history is kept). With
         * a measured [activity] the target is the sedentary target plus the kcal burned by that activity, so the
         * activity level does not count the same exercise twice.
         */
        fun of(
            entries: List<MealEntry>,
            profile: UserProfile?,
            date: LocalDate,
            activity: DailyActivity? = null,
        ): DailyCalorieSummary {
            val consumed = entries.sumOf { it.kcal }
            val breakdown =
                if (profile != null && activity != null) activityBreakdown(profile, date, activity) else null
            val target =
                breakdown?.let { it.baseKcal + it.activityKcal }
                    ?: profile?.let { CalorieTargetCalculator.dailyTarget(it, ageOn(it, date)).kcal }
            return DailyCalorieSummary(
                consumedKcal = consumed,
                targetKcal = target,
                remainingKcal = target?.let { it - consumed },
                activityBreakdown = breakdown,
            )
        }

        private fun activityBreakdown(
            profile: UserProfile,
            date: LocalDate,
            activity: DailyActivity,
        ): ActivityBreakdown {
            val base = CalorieTargetCalculator.dailyTarget(profile, ageOn(profile, date), ActivityLevel.SEDENTARY).kcal
            val activityKcal =
                ActivityEnergy.walkingKcal(activity.steps, profile) +
                    ActivityEnergy.strengthTrainingKcal(activity.workoutSets, profile)
            return ActivityBreakdown(baseKcal = base, activityKcal = activityKcal.roundToInt(), steps = activity.steps)
        }

        private fun ageOn(
            profile: UserProfile,
            date: LocalDate,
        ): Int = AgeCalculator.ageInYears(profile.birthDate, date)
    }
}

package com.katarem.yourvitality.domain.profile

import kotlin.math.max
import kotlin.math.roundToInt

/** Daily calorie target; [floorApplied] tells whether the safety floor replaced the computed value. */
data class CalorieTarget(
    val kcal: Int,
    val floorApplied: Boolean,
)

/**
 * Mifflin-St Jeor BMR × activity factor + goal adjustment, never below
 * max(BMR, 1200 kcal for women / 1500 kcal for men).
 */
object CalorieTargetCalculator {
    private const val WEIGHT_COEFFICIENT = 10.0
    private const val HEIGHT_COEFFICIENT = 6.25
    private const val AGE_COEFFICIENT = 5.0
    private const val MALE_CONSTANT = 5.0
    private const val FEMALE_CONSTANT = -161.0
    private const val MALE_MINIMUM_KCAL = 1500.0
    private const val FEMALE_MINIMUM_KCAL = 1200.0

    // The six parameters are exactly the inputs of the formula; grouping them would only hide that.
    @Suppress("LongParameterList")
    fun dailyTarget(
        ageYears: Int,
        sex: Sex,
        weightKg: Double,
        heightCm: Double,
        activityLevel: ActivityLevel,
        goal: WeightGoal,
    ): CalorieTarget {
        val bmr = basalMetabolicRate(ageYears, sex, weightKg, heightCm)
        val raw = bmr * activityLevel.factor + goal.adjustmentKcal
        val floor = max(bmr, minimumKcal(sex))
        // Rounding happens only once, at the end, so intermediate decimals are not lost.
        return if (raw < floor) {
            CalorieTarget(kcal = floor.roundToInt(), floorApplied = true)
        } else {
            CalorieTarget(kcal = raw.roundToInt(), floorApplied = false)
        }
    }

    /**
     * [activityLevel] replaces the profile's own level, e.g. [ActivityLevel.SEDENTARY] while measured activity is
     * added on top instead.
     */
    fun dailyTarget(
        profile: UserProfile,
        ageYears: Int,
        activityLevel: ActivityLevel = profile.activityLevel,
    ): CalorieTarget =
        dailyTarget(
            ageYears = ageYears,
            sex = profile.sex,
            weightKg = profile.weightKg,
            heightCm = profile.heightCm,
            activityLevel = activityLevel,
            goal = profile.goal,
        )

    private fun basalMetabolicRate(
        ageYears: Int,
        sex: Sex,
        weightKg: Double,
        heightCm: Double,
    ): Double {
        val sexConstant =
            when (sex) {
                Sex.MALE -> MALE_CONSTANT
                Sex.FEMALE -> FEMALE_CONSTANT
            }
        return WEIGHT_COEFFICIENT * weightKg + HEIGHT_COEFFICIENT * heightCm - AGE_COEFFICIENT * ageYears + sexConstant
    }

    private fun minimumKcal(sex: Sex): Double =
        when (sex) {
            Sex.MALE -> MALE_MINIMUM_KCAL
            Sex.FEMALE -> FEMALE_MINIMUM_KCAL
        }
}

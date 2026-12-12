package com.katarem.yourvitality.domain.profile

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CalorieTargetCalculatorTest {
    @Test
    fun moderatelyActiveManMaintainingGetsBmrTimesFactor() {
        val target =
            CalorieTargetCalculator.dailyTarget(
                30,
                Sex.MALE,
                80.0,
                180.0,
                ActivityLevel.MODERATE,
                WeightGoal.MAINTAIN,
            )

        assertEquals(CalorieTarget(kcal = 2759, floorApplied = false), target)
    }

    @Test
    fun losingWeightSubtracts500Kcal() {
        val target =
            CalorieTargetCalculator.dailyTarget(
                30,
                Sex.MALE,
                80.0,
                180.0,
                ActivityLevel.MODERATE,
                WeightGoal.LOSE,
            )

        assertEquals(CalorieTarget(kcal = 2259, floorApplied = false), target)
    }

    @Test
    fun gainingWeightAdds300Kcal() {
        val target =
            CalorieTargetCalculator.dailyTarget(
                40,
                Sex.MALE,
                90.0,
                175.0,
                ActivityLevel.VERY_ACTIVE,
                WeightGoal.GAIN,
            )

        assertEquals(CalorieTarget(kcal = 3718, floorApplied = false), target)
    }

    @Test
    fun targetBelowBmrIsRaisedToTheRoundedBmr() {
        // BMR = 1345.25, which is above the 1200 kcal minimum for women.
        val target =
            CalorieTargetCalculator.dailyTarget(
                25,
                Sex.FEMALE,
                60.0,
                165.0,
                ActivityLevel.SEDENTARY,
                WeightGoal.LOSE,
            )

        assertEquals(CalorieTarget(kcal = 1345, floorApplied = true), target)
    }

    @Test
    fun womanTargetNeverGoesBelow1200Kcal() {
        val target =
            CalorieTargetCalculator.dailyTarget(
                70,
                Sex.FEMALE,
                45.0,
                150.0,
                ActivityLevel.SEDENTARY,
                WeightGoal.MAINTAIN,
            )

        assertEquals(CalorieTarget(kcal = 1200, floorApplied = true), target)
    }

    @Test
    fun manTargetNeverGoesBelow1500Kcal() {
        val target =
            CalorieTargetCalculator.dailyTarget(
                80,
                Sex.MALE,
                50.0,
                160.0,
                ActivityLevel.SEDENTARY,
                WeightGoal.MAINTAIN,
            )

        assertEquals(CalorieTarget(kcal = 1500, floorApplied = true), target)
    }

    @Test
    fun eachActivityLevelAppliesItsFactor() {
        val expectedKcalByLevel =
            mapOf(
                ActivityLevel.SEDENTARY to 1584,
                ActivityLevel.LIGHT to 1815,
                ActivityLevel.MODERATE to 2046,
                ActivityLevel.ACTIVE to 2277,
                ActivityLevel.VERY_ACTIVE to 2508,
            )

        val actualKcalByLevel =
            ActivityLevel.entries.associateWith { level ->
                CalorieTargetCalculator.dailyTarget(30, Sex.FEMALE, 60.0, 165.0, level, WeightGoal.MAINTAIN)
            }

        assertEquals(expectedKcalByLevel.mapValues { CalorieTarget(it.value, floorApplied = false) }, actualKcalByLevel)
    }

    @Test
    fun profileOverloadUsesTheProfileFields() {
        val profile =
            UserProfile(
                birthDate = LocalDate(1996, 6, 15),
                sex = Sex.MALE,
                weightKg = 80.0,
                heightCm = 180.0,
                activityLevel = ActivityLevel.MODERATE,
                goal = WeightGoal.MAINTAIN,
            )

        val target = CalorieTargetCalculator.dailyTarget(profile, ageYears = 30)

        assertEquals(CalorieTarget(kcal = 2759, floorApplied = false), target)
    }
}

package com.katarem.yourvitality.domain.meal

import com.katarem.yourvitality.domain.activity.DailyActivity
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.WeightGoal
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DailyCalorieSummaryTest {
    private val monday = LocalDate(2027, 1, 4)

    // 37 years on 2027-01-04: BMR 1285.25 x 1.2 = 1542.3 -> 1542 kcal, above the floor.
    private val profile =
        UserProfile(
            birthDate = LocalDate(1990, 1, 4),
            sex = Sex.FEMALE,
            weightKg = 60.0,
            heightCm = 165.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = WeightGoal.MAINTAIN,
        )

    @Test
    fun remainingIsTargetMinusConsumed() {
        val summary = DailyCalorieSummary.of(listOf(entry(650)), profile, monday)

        assertEquals(DailyCalorieSummary(consumedKcal = 650, targetKcal = 1542, remainingKcal = 892), summary)
    }

    @Test
    fun remainingIsNegativeWhenTheTargetIsExceeded() {
        val summary = DailyCalorieSummary.of(listOf(entry(1000), entry(700)), profile, monday)

        assertEquals(DailyCalorieSummary(consumedKcal = 1700, targetKcal = 1542, remainingKcal = -158), summary)
    }

    @Test
    fun withoutProfileThereIsNoTargetNorRemaining() {
        val summary = DailyCalorieSummary.of(listOf(entry(650)), profile = null, date = monday)

        assertEquals(DailyCalorieSummary(consumedKcal = 650, targetKcal = null, remainingKcal = null), summary)
    }

    @Test
    fun emptyDayConsumesNothing() {
        assertEquals(
            DailyCalorieSummary(consumedKcal = 0, targetKcal = 1542, remainingKcal = 1542),
            DailyCalorieSummary.of(emptyList(), profile, monday),
        )
        assertEquals(
            DailyCalorieSummary(consumedKcal = 0, targetKcal = null, remainingKcal = null),
            DailyCalorieSummary.of(emptyList(), profile = null, date = monday),
        )
    }

    @Test
    fun targetUsesTheAgeOnTheViewedDay() {
        // The day before the 37th birthday the user is 36: BMR + 5 kcal -> 1548.3 -> 1548 kcal.
        val summary = DailyCalorieSummary.of(emptyList(), profile, LocalDate(2027, 1, 3))

        assertEquals(1548, summary.targetKcal)
    }

    @Test
    fun measuredActivityReplacesTheActivityLevelWithTheSedentaryTargetPlusTheBurnedKcal() {
        // Moderate alone would give 1285.25 × 1.55 = 1992 kcal. Measured: sedentary 1542 + 10000 steps (204.435 kcal)
        // + 16 sets (2.5 × 60 kg × 32/60 h = 80 kcal) = 1542 + 284.
        val moderate = profile.copy(activityLevel = ActivityLevel.MODERATE)

        val summary =
            DailyCalorieSummary.of(
                entries = listOf(entry(650)),
                profile = moderate,
                date = monday,
                activity = DailyActivity(steps = 10_000, workoutSets = 16),
            )

        assertEquals(
            DailyCalorieSummary(
                consumedKcal = 650,
                targetKcal = 1826,
                remainingKcal = 1176,
                activityBreakdown =
                    DailyCalorieSummary.ActivityBreakdown(baseKcal = 1542, activityKcal = 284, steps = 10_000),
            ),
            summary,
        )
        assertEquals(1992, DailyCalorieSummary.of(emptyList(), moderate, monday).targetKcal)
    }

    @Test
    fun theSafetyFloorAppliesToTheBaseAndTheActivityIsAddedOnTop() {
        // 1542 − 500 = 1042 is below max(BMR 1285.25, 1200): the base is 1285, plus 204 kcal of walking.
        val losing = profile.copy(goal = WeightGoal.LOSE)

        val summary =
            DailyCalorieSummary.of(emptyList(), losing, monday, DailyActivity(steps = 10_000, workoutSets = 0))

        assertEquals(DailyCalorieSummary.ActivityBreakdown(1285, 204, 10_000), summary.activityBreakdown)
        assertEquals(1489, summary.targetKcal)
    }

    @Test
    fun aDayWithoutActivityKeepsTheSedentaryTarget() {
        val summary = DailyCalorieSummary.of(emptyList(), profile, monday, DailyActivity(steps = 0, workoutSets = 0))

        assertEquals(1542, summary.targetKcal)
        assertEquals(DailyCalorieSummary.ActivityBreakdown(1542, 0, 0), summary.activityBreakdown)
    }

    @Test
    fun withoutProfileMeasuredActivityGivesNoTarget() {
        val summary =
            DailyCalorieSummary.of(emptyList(), profile = null, date = monday, activity = DailyActivity(5_000, 10))

        assertEquals(DailyCalorieSummary(consumedKcal = 0, targetKcal = null, remainingKcal = null), summary)
    }

    private fun entry(kcal: Int) =
        MealEntry(
            id = 1,
            date = monday,
            mealType = MealType.LUNCH,
            name = "Paella",
            kcal = kcal,
            loggedAt = Instant.parse("2027-01-04T12:00:00Z"),
        )
}

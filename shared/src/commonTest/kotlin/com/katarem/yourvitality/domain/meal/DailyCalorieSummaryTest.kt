package com.katarem.yourvitality.domain.meal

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

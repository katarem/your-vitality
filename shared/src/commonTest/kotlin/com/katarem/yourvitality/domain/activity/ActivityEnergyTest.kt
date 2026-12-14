package com.katarem.yourvitality.domain.activity

import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.WeightGoal
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityEnergyTest {
    private val man =
        UserProfile(
            birthDate = LocalDate(1990, 1, 4),
            sex = Sex.MALE,
            weightKg = 70.0,
            heightCm = 175.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = WeightGoal.MAINTAIN,
        )
    private val woman = man.copy(sex = Sex.FEMALE, weightKg = 60.0, heightCm = 165.0)

    @Test
    fun walkingBurnsHalfAKcalPerKgAndKmWithAStrideFromTheHeight() {
        // Stride 1.75 m × 0.415 = 0.72625 m; 8000 steps = 5.81 km; × 70 kg × 0.5 = 203.35 kcal.
        assertEquals(203.35, ActivityEnergy.walkingKcal(8_000, man), absoluteTolerance = 0.001)
        // Stride 1.65 m × 0.413 = 0.68145 m; 10000 steps = 6.8145 km; × 60 kg × 0.5 = 204.435 kcal.
        assertEquals(204.435, ActivityEnergy.walkingKcal(10_000, woman), absoluteTolerance = 0.001)
    }

    @Test
    fun noStepsBurnNothing() {
        assertEquals(0.0, ActivityEnergy.walkingKcal(0, man))
    }

    @Test
    fun strengthTrainingBurnsTheNetMetOverTwoMinutesPerSet() {
        // 16 sets = 32 min; (3.5 − 1) × 70 kg × 32/60 h = 93.33 kcal.
        assertEquals(93.333, ActivityEnergy.strengthTrainingKcal(16, man), absoluteTolerance = 0.001)
        assertEquals(0.0, ActivityEnergy.strengthTrainingKcal(0, man))
    }
}

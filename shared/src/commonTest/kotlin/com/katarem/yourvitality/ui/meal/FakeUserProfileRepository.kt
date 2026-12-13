package com.katarem.yourvitality.ui.meal

import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.profile.WeightGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

/** In-memory profile for the meal and Home tests; `null` until a profile is set. */
class FakeUserProfileRepository(
    initial: UserProfile? = null,
) : UserProfileRepository {
    private val stored = MutableStateFlow(initial)

    override val profile: Flow<UserProfile?> = stored

    override suspend fun save(profile: UserProfile) {
        stored.value = profile
    }

    companion object {
        /** Female, 37 years on 2027-01-04, 60 kg, 165 cm, sedentary, maintaining: 1542 kcal/day. */
        val referenceProfile =
            UserProfile(
                birthDate = LocalDate(1990, 1, 4),
                sex = Sex.FEMALE,
                weightKg = 60.0,
                heightCm = 165.0,
                activityLevel = ActivityLevel.SEDENTARY,
                goal = WeightGoal.MAINTAIN,
            )
    }
}

package com.katarem.yourvitality.data.profile

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.profile.WeightGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Stores the profile in a Preferences DataStore; the birth date is kept as epoch days. */
class DataStoreUserProfileRepository(
    private val dataStore: DataStore<Preferences>,
) : UserProfileRepository {
    override val profile: Flow<UserProfile?> = dataStore.data.map { it.toUserProfile() }

    override suspend fun save(profile: UserProfile) {
        dataStore.edit { preferences ->
            preferences[Keys.birthDateEpochDays] = profile.birthDate.toEpochDays()
            preferences[Keys.sex] = profile.sex.name
            preferences[Keys.weightKg] = profile.weightKg
            preferences[Keys.heightCm] = profile.heightCm
            preferences[Keys.activityLevel] = profile.activityLevel.name
            preferences[Keys.goal] = profile.goal.name
        }
    }

    /**
     * Returns `null` when any field is missing or unknown, so a partial profile is never exposed.
     * One guard per stored field reads clearer than a single condition over six nullable values.
     */
    @Suppress("ReturnCount")
    private fun Preferences.toUserProfile(): UserProfile? {
        val birthDateEpochDays = this[Keys.birthDateEpochDays] ?: return null
        val sex = this[Keys.sex]?.let { name -> Sex.entries.firstOrNull { it.name == name } } ?: return null
        val weightKg = this[Keys.weightKg] ?: return null
        val heightCm = this[Keys.heightCm] ?: return null
        val activityLevel =
            this[Keys.activityLevel]?.let { name -> ActivityLevel.entries.firstOrNull { it.name == name } }
                ?: return null
        val goal = this[Keys.goal]?.let { name -> WeightGoal.entries.firstOrNull { it.name == name } } ?: return null
        return UserProfile(
            birthDate = LocalDate.fromEpochDays(birthDateEpochDays),
            sex = sex,
            weightKg = weightKg,
            heightCm = heightCm,
            activityLevel = activityLevel,
            goal = goal,
        )
    }

    private object Keys {
        val birthDateEpochDays = longPreferencesKey("birth_date_epoch_days")
        val sex = stringPreferencesKey("sex")
        val weightKg = doublePreferencesKey("weight_kg")
        val heightCm = doublePreferencesKey("height_cm")
        val activityLevel = stringPreferencesKey("activity_level")
        val goal = stringPreferencesKey("goal")
    }
}

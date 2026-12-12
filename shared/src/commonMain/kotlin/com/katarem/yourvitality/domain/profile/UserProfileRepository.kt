package com.katarem.yourvitality.domain.profile

import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    /** The saved profile, or `null` until the user saves one for the first time. */
    val profile: Flow<UserProfile?>

    suspend fun save(profile: UserProfile)
}

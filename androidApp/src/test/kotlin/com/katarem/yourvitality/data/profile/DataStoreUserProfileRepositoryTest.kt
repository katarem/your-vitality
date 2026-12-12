package com.katarem.yourvitality.data.profile

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.WeightGoal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DataStoreUserProfileRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val openScopes = mutableListOf<CoroutineScope>()

    private val profileFile: File by lazy { temporaryFolder.root.resolve("user_profile.preferences_pb") }

    @After
    fun tearDown() =
        runTest {
            openScopes.forEach { it.coroutineContext.job.cancelAndJoin() }
            stopKoin()
        }

    @Test
    fun savedProfileIsReadBackByAnotherInstanceOnTheSameFile() =
        runTest {
            val writingScope = newDataStoreScope()
            DataStoreUserProfileRepository(dataStoreOn(profileFile, writingScope)).save(maleProfile)
            // DataStore allows a single active instance per file, so the writer is closed before reopening.
            writingScope.coroutineContext.job.cancelAndJoin()

            val reread = DataStoreUserProfileRepository(dataStoreOn(profileFile, newDataStoreScope())).profile.first()

            assertEquals(maleProfile, reread)
        }

    @Test
    fun profileIsNullBeforeAnythingIsSaved() =
        runTest {
            val repository = DataStoreUserProfileRepository(dataStoreOn(profileFile, newDataStoreScope()))

            assertNull(repository.profile.first())
        }

    @Test
    fun savingAgainReplacesThePreviousProfileAndKeepsDecimals() =
        runTest {
            val repository = DataStoreUserProfileRepository(dataStoreOn(profileFile, newDataStoreScope()))
            val updated =
                maleProfile.copy(
                    birthDate = LocalDate(2000, 2, 29),
                    sex = Sex.FEMALE,
                    weightKg = 62.5,
                    heightCm = 167.3,
                    activityLevel = ActivityLevel.VERY_ACTIVE,
                    goal = WeightGoal.GAIN,
                )

            repository.save(maleProfile)
            repository.save(updated)

            assertEquals(updated, repository.profile.first())
        }

    private fun newDataStoreScope(): CoroutineScope = CoroutineScope(Dispatchers.IO + Job()).also(openScopes::add)

    private fun dataStoreOn(
        file: File,
        scope: CoroutineScope,
    ) = PreferenceDataStoreFactory.createWithPath(scope = scope) { file.toOkioPath() }

    private companion object {
        val maleProfile =
            UserProfile(
                birthDate = LocalDate(1996, 6, 15),
                sex = Sex.MALE,
                weightKg = 80.0,
                heightCm = 180.0,
                activityLevel = ActivityLevel.MODERATE,
                goal = WeightGoal.MAINTAIN,
            )
    }
}

package com.katarem.yourvitality.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.katarem.yourvitality.data.activity.AndroidActivityRecognitionPermission
import com.katarem.yourvitality.data.activity.AndroidStepReadingAlarmScheduler
import com.katarem.yourvitality.data.activity.AndroidStepSensor
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.data.food.AndroidFoodRecognizer
import com.katarem.yourvitality.data.food.BundledDishCatalog
import com.katarem.yourvitality.data.food.LiteRtFoodImageClassifier
import com.katarem.yourvitality.data.reminder.AndroidNotificationPermission
import com.katarem.yourvitality.data.reminder.AndroidReminderAlarmScheduler
import com.katarem.yourvitality.data.reminder.AndroidReminderNotifier
import com.katarem.yourvitality.data.update.AndroidUpdateInstaller
import com.katarem.yourvitality.data.update.HttpReleasesSource
import com.katarem.yourvitality.data.update.ReleasesSource
import com.katarem.yourvitality.domain.activity.StepReadingAlarmScheduler
import com.katarem.yourvitality.domain.activity.StepSensor
import com.katarem.yourvitality.domain.food.FoodImageClassifier
import com.katarem.yourvitality.domain.food.FoodRecognizer
import com.katarem.yourvitality.domain.reminder.ReminderAlarmScheduler
import com.katarem.yourvitality.domain.reminder.ReminderNotifier
import com.katarem.yourvitality.domain.update.UpdateInstaller
import com.katarem.yourvitality.platform.ActivityRecognitionPermission
import com.katarem.yourvitality.platform.NotificationPermission
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.resources.Res
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import kotlin.time.Clock

/** File name of the profile DataStore inside the app private `filesDir` (excluded from cloud backup). */
const val USER_PROFILE_DATASTORE_FILE = "user_profile.preferences_pb"

/** File name of the reminder settings DataStore inside the app private `filesDir` (excluded from cloud backup). */
const val REMINDER_SETTINGS_DATASTORE_FILE = "reminder_settings.preferences_pb"

/** File name of the step tracking settings DataStore inside the app private `filesDir` (excluded from cloud backup). */
const val STEP_TRACKING_DATASTORE_FILE = "step_tracking.preferences_pb"

/** File name of the Room database inside the app private `databases/` dir (excluded from cloud backup). */
const val YOUR_VITALITY_DATABASE_FILE = "your_vitality.db"

val androidPlatformModule =
    module {
        single<Clock> { Clock.System }
        // Read on every call so a time zone change is picked up without restarting the app.
        single<TimeZoneProvider> { TimeZoneProvider { TimeZone.currentSystemDefault() } }
        single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
        single<DataStore<Preferences>>(UserProfileDataStore) {
            val ioDispatcher = get<CoroutineDispatcher>(IoDispatcher)
            PreferenceDataStoreFactory.createWithPath(scope = CoroutineScope(ioDispatcher + SupervisorJob())) {
                androidContext().filesDir.resolve(USER_PROFILE_DATASTORE_FILE).toOkioPath()
            }
        }
        single<DataStore<Preferences>>(ReminderSettingsDataStore) {
            val ioDispatcher = get<CoroutineDispatcher>(IoDispatcher)
            PreferenceDataStoreFactory.createWithPath(scope = CoroutineScope(ioDispatcher + SupervisorJob())) {
                androidContext().filesDir.resolve(REMINDER_SETTINGS_DATASTORE_FILE).toOkioPath()
            }
        }
        single<DataStore<Preferences>>(StepTrackingDataStore) {
            val ioDispatcher = get<CoroutineDispatcher>(IoDispatcher)
            PreferenceDataStoreFactory.createWithPath(scope = CoroutineScope(ioDispatcher + SupervisorJob())) {
                androidContext().filesDir.resolve(STEP_TRACKING_DATASTORE_FILE).toOkioPath()
            }
        }
        single<CoroutineScope>(ApplicationScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        single<YourVitalityDatabase> {
            Room
                .databaseBuilder<YourVitalityDatabase>(
                    context = androidContext(),
                    name = androidContext().getDatabasePath(YOUR_VITALITY_DATABASE_FILE).absolutePath,
                ).setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(get<CoroutineDispatcher>(IoDispatcher))
                .build()
        }
        single<ReleasesSource> { HttpReleasesSource(ioDispatcher = get(IoDispatcher)) }
        single<ReminderAlarmScheduler> { AndroidReminderAlarmScheduler(context = androidContext()) }
        single<NotificationPermission> { AndroidNotificationPermission(context = androidContext()) }
        single<ReminderNotifier> { AndroidReminderNotifier(context = androidContext(), permission = get()) }
        single<ActivityRecognitionPermission> { AndroidActivityRecognitionPermission(context = androidContext()) }
        single<StepSensor> { AndroidStepSensor(context = androidContext(), permission = get()) }
        single<StepReadingAlarmScheduler> { AndroidStepReadingAlarmScheduler(context = androidContext()) }
        single<FoodImageClassifier> {
            LiteRtFoodImageClassifier(context = androidContext(), modelAssetPath = foodModelAssetPath())
        }
        single<FoodRecognizer> {
            AndroidFoodRecognizer(
                contentResolver = androidContext().contentResolver,
                classifier = get(),
                catalog = get(),
                dispatcher = get(IoDispatcher),
            )
        }
        single<UpdateInstaller> {
            AndroidUpdateInstaller(context = androidContext(), ioDispatcher = get(IoDispatcher))
        }
    }

/** Compose resources are packaged as APK assets; LiteRT memory-maps the model from there. */
private fun foodModelAssetPath(): String {
    val uri = Res.getUri(BundledDishCatalog.FOOD_MODEL_PATH)
    require(uri.startsWith(ANDROID_ASSET_URI_PREFIX)) { "The food model is not an APK asset: $uri" }
    return uri.removePrefix(ANDROID_ASSET_URI_PREFIX)
}

private const val ANDROID_ASSET_URI_PREFIX = "file:///android_asset/"

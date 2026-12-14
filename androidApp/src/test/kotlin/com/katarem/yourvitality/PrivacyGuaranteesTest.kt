package com.katarem.yourvitality

import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.xmlpull.v1.XmlPullParser

/**
 * The app asks only for the permissions the updater, the workout reminders and step counting need (food photos need
 * none: the system photo picker and camera app do the work), and keeps personal data out of cloud backups.
 */
@RunWith(RobolectricTestRunner::class)
class PrivacyGuaranteesTest {
    private val application = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun manifestRequestsOnlyTheUpdaterReminderAndStepCountingPermissions() {
        val requestedPermissions =
            application.packageManager
                .getPackageInfo(application.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toSet()

        assertEquals(
            setOf(
                "android.permission.INTERNET",
                "android.permission.REQUEST_INSTALL_PACKAGES",
                // Workout reminders; no exact alarm permission (see ADR 0002).
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                // Step counting: reading the step counter.
                "android.permission.ACTIVITY_RECOGNITION",
                // Added by androidx.core to protect its non-exported dynamic receivers.
                "${application.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            ),
            requestedPermissions,
        )
    }

    @Test
    fun installResultReceiverIsNotExported() {
        assertFalse(receiverNamed(".InstallResultReceiver").exported)
    }

    @Test
    fun reminderReceiverIsNotExported() {
        assertFalse(receiverNamed(".ReminderReceiver").exported)
    }

    @Test
    fun stepReadingReceiverIsNotExported() {
        assertFalse(receiverNamed(".StepReadingReceiver").exported)
    }

    @Test
    fun foodPhotoProviderIsNotExportedAndOnlyGrantsPerPhotoAccess() {
        val provider =
            application.packageManager
                .getPackageInfo(application.packageName, PackageManager.GET_PROVIDERS)
                .providers
                .orEmpty()
                .single { it.authority == "${application.packageName}.foodphotos" }

        assertFalse(provider.exported)
        assertTrue(provider.grantUriPermissions)
    }

    private fun receiverNamed(suffix: String): ActivityInfo =
        application.packageManager
            .getPackageInfo(application.packageName, PackageManager.GET_RECEIVERS)
            .receivers
            .orEmpty()
            .single { it.name.endsWith(suffix) }

    @Test
    fun legacyBackupIsDisabled() {
        assertEquals(0, application.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun cloudBackupExcludesEveryDataDomain() {
        val rules = parseDataExtractionRules()

        assertEquals(
            setOf(
                Exclusion("root", "."),
                Exclusion("file", "."),
                Exclusion("database", "."),
                Exclusion("sharedpref", "."),
                Exclusion("external", "."),
            ),
            rules.cloudBackupExclusions,
        )
    }

    @Test
    fun deviceTransferIsNotRestricted() {
        val rules = parseDataExtractionRules()

        assertFalse("<device-transfer> must not be declared", rules.declaresDeviceTransfer)
    }

    private fun parseDataExtractionRules(): DataExtractionRules =
        application.resources.getXml(R.xml.data_extraction_rules).use { parser -> parser.readRules() }

    private fun XmlResourceParser.readRules(): DataExtractionRules {
        val exclusions = mutableSetOf<Exclusion>()
        var declaresDeviceTransfer = false
        var insideCloudBackup = false
        while (next() != XmlPullParser.END_DOCUMENT) {
            when {
                eventType == XmlPullParser.START_TAG && name == "device-transfer" -> {
                    declaresDeviceTransfer = true
                }

                eventType == XmlPullParser.START_TAG && name == "cloud-backup" -> {
                    insideCloudBackup = true
                }

                eventType == XmlPullParser.END_TAG && name == "cloud-backup" -> {
                    insideCloudBackup = false
                }

                eventType == XmlPullParser.START_TAG && name == "exclude" && insideCloudBackup -> {
                    exclusions += Exclusion(getAttributeValue(null, "domain"), getAttributeValue(null, "path"))
                }
            }
        }
        return DataExtractionRules(exclusions, declaresDeviceTransfer)
    }

    private data class Exclusion(
        val domain: String?,
        val path: String?,
    )

    private data class DataExtractionRules(
        val cloudBackupExclusions: Set<Exclusion>,
        val declaresDeviceTransfer: Boolean,
    )
}

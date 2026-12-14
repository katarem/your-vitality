package com.katarem.yourvitality.data.activity

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.katarem.yourvitality.di.ApplicationScope
import com.katarem.yourvitality.domain.activity.StepTracking
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okio.IOException
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.time.Instant

/**
 * Handles the daily step reading alarm and the system events after which a pending alarm is lost or wrong: a reboot,
 * a clock or time zone change and an app update. In every case the step counter is read once, if counting is active,
 * and the next reading is scheduled. After a reboot that reading credits the steps taken since the boot; the daily
 * alarm's reading is credited to the day it was due, even when it arrives after midnight. Declared
 * non-exported in the app manifest: only the system and this app's own alarm can reach it.
 */
class StepReadingReceiver :
    BroadcastReceiver(),
    KoinComponent {
    @Suppress("SwallowedException")
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in HANDLED_ACTIONS) return
        // Resolved before the coroutine starts, so the work never reaches for Koin after it was stopped.
        val stepTracking: StepTracking = get()
        val applicationScope: CoroutineScope = get(ApplicationScope)
        val dueAt =
            intent
                .takeIf {
                    it.action == StepIntents.ACTION_STEP_READING_DUE &&
                        it.hasExtra(StepIntents.EXTRA_DUE_AT_EPOCH_MS)
                }?.let { Instant.fromEpochMilliseconds(it.getLongExtra(StepIntents.EXTRA_DUE_AT_EPOCH_MS, 0)) }
        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                stepTracking.recordScheduledReading(dueAt)
            } catch (error: IOException) {
                // Storage could not be read; the next app start or system event schedules the reading again.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val HANDLED_ACTIONS =
            setOf(
                StepIntents.ACTION_STEP_READING_DUE,
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
            )
    }
}

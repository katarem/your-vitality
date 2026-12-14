package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.reminder.DataStoreWorkoutReminderSettingsRepository
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettingsRepository
import com.katarem.yourvitality.domain.reminder.WorkoutReminders
import com.katarem.yourvitality.ui.reminder.WorkoutRemindersViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Workout reminders. The platform module provides the reminder DataStore, the alarm scheduler, the notifier and the
 * notification permission.
 */
val remindersModule =
    module {
        single<WorkoutReminderSettingsRepository> {
            DataStoreWorkoutReminderSettingsRepository(dataStore = get(ReminderSettingsDataStore))
        }
        single {
            WorkoutReminders(
                settingsRepository = get(),
                planRepository = get(),
                scheduler = get(),
                notifier = get(),
                clock = get(),
                timeZoneProvider = get(),
            )
        }
        viewModel { WorkoutRemindersViewModel(reminders = get(), permission = get()) }
    }

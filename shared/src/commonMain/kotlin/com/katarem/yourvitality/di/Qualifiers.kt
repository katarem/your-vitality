package com.katarem.yourvitality.di

import org.koin.core.qualifier.named

/** Dispatcher for blocking I/O, provided by the platform module. */
val IoDispatcher = named("IoDispatcher")

/** Preferences DataStore that holds the user profile, provided by the platform module. */
val UserProfileDataStore = named("UserProfileDataStore")

/** Preferences DataStore that holds the workout reminder settings, provided by the platform module. */
val ReminderSettingsDataStore = named("ReminderSettingsDataStore")

/** Preferences DataStore that holds the step tracking settings, provided by the platform module. */
val StepTrackingDataStore = named("StepTrackingDataStore")

/** Scope for work that outlives any screen, e.g. handling a reminder alarm; provided by the platform module. */
val ApplicationScope = named("ApplicationScope")

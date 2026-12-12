package com.katarem.yourvitality.di

import org.koin.core.qualifier.named

/** Dispatcher for blocking I/O, provided by the platform module. */
val IoDispatcher = named("IoDispatcher")

/** Preferences DataStore that holds the user profile, provided by the platform module. */
val UserProfileDataStore = named("UserProfileDataStore")

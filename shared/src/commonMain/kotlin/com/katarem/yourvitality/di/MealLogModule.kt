package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.data.food.BundledFoodCatalogs
import com.katarem.yourvitality.data.meal.MealEntryDao
import com.katarem.yourvitality.data.meal.RoomMealLogRepository
import com.katarem.yourvitality.domain.food.FoodSearchProvider
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorViewModel
import com.katarem.yourvitality.ui.meal.log.MealLogViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Meal log; the [YourVitalityDatabase] and the food recognizer (which runs the on-device models) are provided by the
 * platform module.
 */
val mealLogModule =
    module {
        single<MealEntryDao> { get<YourVitalityDatabase>().mealEntryDao() }
        single<MealLogRepository> { RoomMealLogRepository(dao = get(), clock = get()) }
        single { BundledFoodCatalogs(ioDispatcher = get(IoDispatcher)) } bind FoodSearchProvider::class
        viewModel {
            MealLogViewModel(
                repository = get(),
                profileRepository = get(),
                activityReader = get(),
                clock = get(),
                timeZoneProvider = get(),
            )
        }
        // The form's target (new entry for a day, or an existing entry) is passed with `parametersOf(target)`.
        viewModel { params ->
            MealEntryEditorViewModel(
                target = params.get(),
                repository = get(),
                foodRecognizer = get(),
                proFoodRecognizer = get(ProFoodRecognizer),
                proFoodModel = get(),
                foodSearchProvider = get(),
            )
        }
    }

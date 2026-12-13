package com.katarem.yourvitality.data.meal

import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

// Only the app writes these columns, so the stored date and meal type always parse.
internal fun MealEntryEntity.toMealEntry(): MealEntry =
    MealEntry(
        id = id,
        date = LocalDate.parse(localDate),
        mealType = MealType.valueOf(mealType),
        name = name,
        kcal = kcal,
        loggedAt = Instant.fromEpochMilliseconds(loggedAtEpochMs),
    )

internal fun MealEntry.toNewEntity(loggedAt: Instant): MealEntryEntity =
    MealEntryEntity(
        localDate = date.toString(),
        mealType = mealType.name,
        name = name,
        kcal = kcal,
        loggedAtEpochMs = loggedAt.toEpochMilliseconds(),
    )

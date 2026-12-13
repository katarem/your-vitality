package com.katarem.yourvitality.ui.meal.editor

import com.katarem.yourvitality.domain.meal.MealType

sealed interface MealEntryValidation {
    /** The checked input: [name] trimmed and [kcal] parsed. */
    data class Valid(
        val name: String,
        val kcal: Int,
        val mealType: MealType,
    ) : MealEntryValidation

    data class Invalid(
        val errors: MealEntryFormErrors,
    ) : MealEntryValidation
}

/** Validates the raw form input: name 1-80 characters after trimming, kcal a whole number 0-5000, a meal type. */
object MealEntryFormValidator {
    const val MAX_NAME_LENGTH = 80
    val kcalRange = 0..5000
    private val wholeNumber = Regex("-?[0-9]+")

    fun validate(
        name: String,
        kcal: String,
        mealType: MealType?,
    ): MealEntryValidation {
        val kcalValue = kcal.trim().toIntOrNull()
        val errors =
            MealEntryFormErrors(
                name = nameError(name),
                kcal = kcalError(kcal.trim(), kcalValue),
                mealTypeMissing = mealType == null,
            )
        if (errors.hasErrors || kcalValue == null || mealType == null) return MealEntryValidation.Invalid(errors)
        return MealEntryValidation.Valid(name = name.trim(), kcal = kcalValue, mealType = mealType)
    }

    private fun nameError(text: String): MealFieldError? =
        when {
            text.isBlank() -> MealFieldError.REQUIRED
            text.trim().length > MAX_NAME_LENGTH -> MealFieldError.NAME_TOO_LONG
            else -> null
        }

    // A whole number too large for an Int is out of range, not malformed.
    private fun kcalError(
        text: String,
        value: Int?,
    ): MealFieldError? =
        when {
            text.isEmpty() -> MealFieldError.REQUIRED
            !wholeNumber.matches(text) -> MealFieldError.INVALID_WHOLE_NUMBER
            value == null || value !in kcalRange -> MealFieldError.KCAL_OUT_OF_RANGE
            else -> null
        }
}

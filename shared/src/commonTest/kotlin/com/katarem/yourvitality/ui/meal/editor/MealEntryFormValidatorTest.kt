package com.katarem.yourvitality.ui.meal.editor

import com.katarem.yourvitality.domain.meal.MealType
import kotlin.test.Test
import kotlin.test.assertEquals

class MealEntryFormValidatorTest {
    @Test
    fun validInputIsTrimmedAndParsed() {
        assertEquals(
            MealEntryValidation.Valid(name = "Paella", kcal = 650, mealType = MealType.LUNCH),
            MealEntryFormValidator.validate(name = "  Paella ", kcal = " 650 ", mealType = MealType.LUNCH),
        )
    }

    @Test
    fun kcalBoundariesAreZeroAndFiveThousand() {
        assertEquals(MealEntryValidation.Valid("Water", 0, MealType.SNACK), validate(kcal = "0", name = "Water"))
        assertEquals(MealEntryValidation.Valid("Feast", 5000, MealType.SNACK), validate(kcal = "5000", name = "Feast"))
        assertEquals(MealFieldError.KCAL_OUT_OF_RANGE, kcalError("-1"))
        assertEquals(MealFieldError.KCAL_OUT_OF_RANGE, kcalError("5001"))
        assertEquals(MealFieldError.KCAL_OUT_OF_RANGE, kcalError("99999999999"))
    }

    @Test
    fun kcalMustBeAWholeNumber() {
        assertEquals(MealFieldError.REQUIRED, kcalError(""))
        assertEquals(MealFieldError.REQUIRED, kcalError("   "))
        assertEquals(MealFieldError.INVALID_WHOLE_NUMBER, kcalError("12.5"))
        assertEquals(MealFieldError.INVALID_WHOLE_NUMBER, kcalError("12,5"))
        assertEquals(MealFieldError.INVALID_WHOLE_NUMBER, kcalError("abc"))
    }

    @Test
    fun nameIsRequiredAndAtMostEightyCharactersAfterTrimming() {
        assertEquals(MealFieldError.REQUIRED, nameError(""))
        assertEquals(MealFieldError.REQUIRED, nameError("   "))
        assertEquals(null, nameError("a".repeat(80)))
        assertEquals(null, nameError("  " + "a".repeat(80) + "  "))
        assertEquals(MealFieldError.NAME_TOO_LONG, nameError("a".repeat(81)))
    }

    @Test
    fun mealTypeIsRequired() {
        val result = MealEntryFormValidator.validate(name = "Paella", kcal = "650", mealType = null)

        assertEquals(MealEntryValidation.Invalid(MealEntryFormErrors(mealTypeMissing = true)), result)
    }

    @Test
    fun everyInvalidFieldIsReportedAtOnce() {
        val result = MealEntryFormValidator.validate(name = " ", kcal = "abc", mealType = null)

        assertEquals(
            MealEntryValidation.Invalid(
                MealEntryFormErrors(
                    name = MealFieldError.REQUIRED,
                    kcal = MealFieldError.INVALID_WHOLE_NUMBER,
                    mealTypeMissing = true,
                ),
            ),
            result,
        )
    }

    private fun validate(
        kcal: String,
        name: String = "Paella",
    ) = MealEntryFormValidator.validate(name = name, kcal = kcal, mealType = MealType.SNACK)

    private fun kcalError(kcal: String): MealFieldError? = (validate(kcal) as MealEntryValidation.Invalid).errors.kcal

    private fun nameError(name: String): MealFieldError? =
        when (val result = MealEntryFormValidator.validate(name = name, kcal = "100", mealType = MealType.LUNCH)) {
            is MealEntryValidation.Invalid -> result.errors.name
            is MealEntryValidation.Valid -> null
        }
}

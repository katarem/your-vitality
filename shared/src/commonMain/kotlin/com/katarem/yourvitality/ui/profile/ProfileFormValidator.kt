package com.katarem.yourvitality.ui.profile

import com.katarem.yourvitality.domain.profile.AgeCalculator
import com.katarem.yourvitality.domain.profile.UserProfile
import kotlinx.datetime.LocalDate

sealed interface ProfileValidation {
    data class Valid(
        val profile: UserProfile,
    ) : ProfileValidation

    data class Invalid(
        val errors: ProfileFormErrors,
    ) : ProfileValidation
}

/** Validates the raw form input: age 14–100, birth date not in the future, weight 30–300 kg, height 100–250 cm. */
object ProfileFormValidator {
    private val ageRange = 14..100
    private val weightRangeKg = 30.0..300.0
    private val heightRangeCm = 100.0..250.0

    fun validate(
        state: ProfileUiState,
        today: LocalDate,
    ): ProfileValidation {
        val birthDate = LocalDate.Formats.ISO.parseOrNull(state.birthDate.trim())
        val weightKg = parseNumber(state.weightKg)
        val heightCm = parseNumber(state.heightCm)
        val errors =
            ProfileFormErrors(
                birthDate = birthDateError(state.birthDate, birthDate, today),
                sex = if (state.sex == null) ProfileFieldError.REQUIRED else null,
                weightKg = numberError(state.weightKg, weightKg, weightRangeKg, ProfileFieldError.WEIGHT_OUT_OF_RANGE),
                heightCm = numberError(state.heightCm, heightCm, heightRangeCm, ProfileFieldError.HEIGHT_OUT_OF_RANGE),
                activityLevel = if (state.activityLevel == null) ProfileFieldError.REQUIRED else null,
                goal = if (state.goal == null) ProfileFieldError.REQUIRED else null,
            )
        if (errors.hasErrors) return ProfileValidation.Invalid(errors)
        return ProfileValidation.Valid(
            UserProfile(
                birthDate = birthDate.validated(),
                sex = state.sex.validated(),
                weightKg = weightKg.validated(),
                heightCm = heightCm.validated(),
                activityLevel = state.activityLevel.validated(),
                goal = state.goal.validated(),
            ),
        )
    }

    private fun birthDateError(
        text: String,
        birthDate: LocalDate?,
        today: LocalDate,
    ): ProfileFieldError? =
        when {
            text.isBlank() -> ProfileFieldError.REQUIRED
            birthDate == null -> ProfileFieldError.INVALID_DATE
            birthDate > today -> ProfileFieldError.FUTURE_DATE
            AgeCalculator.ageInYears(birthDate, today) !in ageRange -> ProfileFieldError.AGE_OUT_OF_RANGE
            else -> null
        }

    private fun numberError(
        text: String,
        value: Double?,
        range: ClosedFloatingPointRange<Double>,
        outOfRange: ProfileFieldError,
    ): ProfileFieldError? =
        when {
            text.isBlank() -> ProfileFieldError.REQUIRED
            value == null -> ProfileFieldError.INVALID_NUMBER
            value !in range -> outOfRange
            else -> null
        }

    /** Accepts both `.` and `,` as decimal separator, as Spanish keyboards type a comma. */
    private fun parseNumber(text: String): Double? =
        text
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it.isFinite() }

    /** Values reach this point only when their field has no error, so `null` is a programming error. */
    private fun <T : Any> T?.validated(): T = checkNotNull(this) { "Field was validated as present" }
}

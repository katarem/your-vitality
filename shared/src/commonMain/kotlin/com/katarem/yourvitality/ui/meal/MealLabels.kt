package com.katarem.yourvitality.ui.meal

import androidx.compose.runtime.Composable
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.meal_date
import com.katarem.yourvitality.resources.meal_date_today
import com.katarem.yourvitality.resources.meal_error_invalid_whole_number
import com.katarem.yourvitality.resources.meal_error_kcal_out_of_range
import com.katarem.yourvitality.resources.meal_error_name_too_long
import com.katarem.yourvitality.resources.meal_error_required
import com.katarem.yourvitality.resources.meal_type_breakfast
import com.katarem.yourvitality.resources.meal_type_dinner
import com.katarem.yourvitality.resources.meal_type_lunch
import com.katarem.yourvitality.resources.meal_type_snack
import com.katarem.yourvitality.resources.month_april
import com.katarem.yourvitality.resources.month_august
import com.katarem.yourvitality.resources.month_december
import com.katarem.yourvitality.resources.month_february
import com.katarem.yourvitality.resources.month_january
import com.katarem.yourvitality.resources.month_july
import com.katarem.yourvitality.resources.month_june
import com.katarem.yourvitality.resources.month_march
import com.katarem.yourvitality.resources.month_may
import com.katarem.yourvitality.resources.month_november
import com.katarem.yourvitality.resources.month_october
import com.katarem.yourvitality.resources.month_september
import com.katarem.yourvitality.ui.meal.editor.MealFieldError
import com.katarem.yourvitality.ui.workout.dayOfWeekLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun mealTypeLabel(mealType: MealType): StringResource =
    when (mealType) {
        MealType.BREAKFAST -> Res.string.meal_type_breakfast
        MealType.LUNCH -> Res.string.meal_type_lunch
        MealType.DINNER -> Res.string.meal_type_dinner
        MealType.SNACK -> Res.string.meal_type_snack
    }

internal fun errorMessage(error: MealFieldError): StringResource =
    when (error) {
        MealFieldError.REQUIRED -> Res.string.meal_error_required
        MealFieldError.NAME_TOO_LONG -> Res.string.meal_error_name_too_long
        MealFieldError.INVALID_WHOLE_NUMBER -> Res.string.meal_error_invalid_whole_number
        MealFieldError.KCAL_OUT_OF_RANGE -> Res.string.meal_error_kcal_out_of_range
    }

/** "Today" for [today], otherwise the localized weekday, day and month: "Sunday, 3 January". */
@Composable
internal fun dayLabel(
    date: LocalDate,
    today: Boolean,
): String =
    if (today) {
        stringResource(Res.string.meal_date_today)
    } else {
        stringResource(
            Res.string.meal_date,
            stringResource(dayOfWeekLabel(date.dayOfWeek)),
            date.day,
            stringResource(monthLabel(date.month)),
        )
    }

private fun monthLabel(month: Month): StringResource =
    when (month) {
        Month.JANUARY -> Res.string.month_january
        Month.FEBRUARY -> Res.string.month_february
        Month.MARCH -> Res.string.month_march
        Month.APRIL -> Res.string.month_april
        Month.MAY -> Res.string.month_may
        Month.JUNE -> Res.string.month_june
        Month.JULY -> Res.string.month_july
        Month.AUGUST -> Res.string.month_august
        Month.SEPTEMBER -> Res.string.month_september
        Month.OCTOBER -> Res.string.month_october
        Month.NOVEMBER -> Res.string.month_november
        Month.DECEMBER -> Res.string.month_december
    }

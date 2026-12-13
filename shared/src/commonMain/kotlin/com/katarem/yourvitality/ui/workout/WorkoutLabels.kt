package com.katarem.yourvitality.ui.workout

import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.day_friday
import com.katarem.yourvitality.resources.day_monday
import com.katarem.yourvitality.resources.day_saturday
import com.katarem.yourvitality.resources.day_short_friday
import com.katarem.yourvitality.resources.day_short_monday
import com.katarem.yourvitality.resources.day_short_saturday
import com.katarem.yourvitality.resources.day_short_sunday
import com.katarem.yourvitality.resources.day_short_thursday
import com.katarem.yourvitality.resources.day_short_tuesday
import com.katarem.yourvitality.resources.day_short_wednesday
import com.katarem.yourvitality.resources.day_sunday
import com.katarem.yourvitality.resources.day_thursday
import com.katarem.yourvitality.resources.day_tuesday
import com.katarem.yourvitality.resources.day_wednesday
import com.katarem.yourvitality.resources.workout_error_day_without_exercises
import com.katarem.yourvitality.resources.workout_error_invalid_number
import com.katarem.yourvitality.resources.workout_error_invalid_whole_number
import com.katarem.yourvitality.resources.workout_error_name_too_long
import com.katarem.yourvitality.resources.workout_error_no_training_days
import com.katarem.yourvitality.resources.workout_error_reps_out_of_range
import com.katarem.yourvitality.resources.workout_error_required
import com.katarem.yourvitality.resources.workout_error_sets_out_of_range
import com.katarem.yourvitality.resources.workout_error_weight_out_of_range
import com.katarem.yourvitality.ui.workout.editor.WorkoutFieldError
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource

internal fun dayOfWeekLabel(dayOfWeek: DayOfWeek): StringResource =
    when (dayOfWeek) {
        DayOfWeek.MONDAY -> Res.string.day_monday
        DayOfWeek.TUESDAY -> Res.string.day_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.day_wednesday
        DayOfWeek.THURSDAY -> Res.string.day_thursday
        DayOfWeek.FRIDAY -> Res.string.day_friday
        DayOfWeek.SATURDAY -> Res.string.day_saturday
        DayOfWeek.SUNDAY -> Res.string.day_sunday
    }

internal fun dayOfWeekShortLabel(dayOfWeek: DayOfWeek): StringResource =
    when (dayOfWeek) {
        DayOfWeek.MONDAY -> Res.string.day_short_monday
        DayOfWeek.TUESDAY -> Res.string.day_short_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.day_short_wednesday
        DayOfWeek.THURSDAY -> Res.string.day_short_thursday
        DayOfWeek.FRIDAY -> Res.string.day_short_friday
        DayOfWeek.SATURDAY -> Res.string.day_short_saturday
        DayOfWeek.SUNDAY -> Res.string.day_short_sunday
    }

internal fun errorMessage(error: WorkoutFieldError): StringResource =
    when (error) {
        WorkoutFieldError.REQUIRED -> Res.string.workout_error_required
        WorkoutFieldError.NAME_TOO_LONG -> Res.string.workout_error_name_too_long
        WorkoutFieldError.INVALID_WHOLE_NUMBER -> Res.string.workout_error_invalid_whole_number
        WorkoutFieldError.INVALID_NUMBER -> Res.string.workout_error_invalid_number
        WorkoutFieldError.SETS_OUT_OF_RANGE -> Res.string.workout_error_sets_out_of_range
        WorkoutFieldError.REPS_OUT_OF_RANGE -> Res.string.workout_error_reps_out_of_range
        WorkoutFieldError.WEIGHT_OUT_OF_RANGE -> Res.string.workout_error_weight_out_of_range
    }

internal val noTrainingDaysMessage: StringResource = Res.string.workout_error_no_training_days

internal val dayWithoutExercisesMessage: StringResource = Res.string.workout_error_day_without_exercises

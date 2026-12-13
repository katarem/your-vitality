package com.katarem.yourvitality.ui.workout

import kotlinx.datetime.DayOfWeek

/**
 * Stable test tags of the workout plan screens, shared by the UI and its tests.
 * Exercise rows are addressed by weekday and position within the day (0-based, in the order they were added).
 */
object WorkoutTags {
    const val PLAN_LIST = "workout_plan_list"
    const val NEW_PLAN = "workout_new_plan"
    const val PLANS_EMPTY = "workout_plans_empty"
    const val PLANS_STORAGE_ERROR = "workout_plans_storage_error"
    const val PLAN_VIEW = "workout_plan_view"
    const val EDIT = "workout_edit"
    const val CANCEL_EDIT = "workout_cancel_edit"
    const val NAME = "workout_name"
    const val NO_TRAINING_DAYS_ERROR = "workout_no_training_days_error"
    const val SAVE = "workout_save"
    const val DELETE = "workout_delete"
    const val LAST_PLAN_NOTICE = "workout_last_plan_notice"
    const val DELETE_DIALOG = "workout_delete_dialog"
    const val DELETE_CONFIRM = "workout_delete_confirm"
    const val DELETE_CANCEL = "workout_delete_cancel"
    const val EDITOR_STORAGE_ERROR = "workout_editor_storage_error"

    /**
     * `workout_plan_1`: the list item of a plan, which opens it in the editor. The item merges its texts
     * (name, "Active", weekdays, exercise count) for accessibility: match them with `hasText` on this node.
     */
    fun plan(planId: Long): String = "workout_plan_$planId"

    /** `workout_set_active_1`: "Set as active" button, shown on every other list item. */
    fun setActive(planId: Long): String = "workout_set_active_$planId"

    /** `workout_day_monday` ... `workout_day_sunday`: the weekday filter chip. */
    fun day(dayOfWeek: DayOfWeek): String = "workout_day_${dayOfWeek.tagName()}"

    /** `workout_add_exercise_monday`: "Add exercise" button of a selected weekday. */
    fun addExercise(dayOfWeek: DayOfWeek): String = "workout_add_exercise_${dayOfWeek.tagName()}"

    /** `workout_day_error_monday`: shown when a selected weekday has no exercises. */
    fun dayError(dayOfWeek: DayOfWeek): String = "workout_day_error_${dayOfWeek.tagName()}"

    /** `workout_exercise_monday_0_name`, `..._sets`, `..._reps`, `..._uses_weight`, `..._weight`, `..._remove`. */
    fun exercise(
        dayOfWeek: DayOfWeek,
        index: Int,
        field: ExerciseField,
    ): String = "workout_exercise_${dayOfWeek.tagName()}_${index}_${field.name.lowercase()}"

    /** Parts of an exercise row: its fields, the "Uses weight" switch row and the remove button. */
    enum class ExerciseField {
        NAME,
        SETS,
        REPS,
        USES_WEIGHT,
        WEIGHT,
        REMOVE,
    }

    private fun DayOfWeek.tagName(): String = name.lowercase()
}

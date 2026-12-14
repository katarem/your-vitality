package com.katarem.yourvitality.ui.profile

import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.WeightGoal

/** Stable test tags of the profile screen, shared by the UI and its tests. */
object ProfileTags {
    const val BIRTH_DATE = "profile_birth_date"
    const val BIRTH_DATE_PICKER_BUTTON = "profile_birth_date_picker_button"
    const val BIRTH_DATE_PICKER = "profile_birth_date_picker"
    const val SEX = "profile_sex"
    const val WEIGHT = "profile_weight"
    const val HEIGHT = "profile_height"
    const val ACTIVITY_LEVEL = "profile_activity"
    const val GOAL = "profile_goal"
    const val SAVE = "profile_save"
    const val TARGET = "profile_target"
    const val FLOOR_NOTICE = "profile_floor_notice"
    const val ACTIVITY_MEASURED_NOTICE = "profile_activity_measured_notice"
    const val STORAGE_ERROR = "profile_storage_error"

    /** `profile_sex_male`, `profile_sex_female`. */
    fun sex(sex: Sex): String = "${SEX}_${sex.name.lowercase()}"

    /** `profile_activity_sedentary` … `profile_activity_very_active`. */
    fun activityLevel(activityLevel: ActivityLevel): String = "${ACTIVITY_LEVEL}_${activityLevel.name.lowercase()}"

    /** `profile_goal_lose`, `profile_goal_maintain`, `profile_goal_gain`. */
    fun goal(goal: WeightGoal): String = "${GOAL}_${goal.name.lowercase()}"
}

package com.katarem.yourvitality.ui.profile

import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.profile_activity_active
import com.katarem.yourvitality.resources.profile_activity_light
import com.katarem.yourvitality.resources.profile_activity_moderate
import com.katarem.yourvitality.resources.profile_activity_sedentary
import com.katarem.yourvitality.resources.profile_activity_very_active
import com.katarem.yourvitality.resources.profile_error_age_out_of_range
import com.katarem.yourvitality.resources.profile_error_future_date
import com.katarem.yourvitality.resources.profile_error_height_out_of_range
import com.katarem.yourvitality.resources.profile_error_invalid_date
import com.katarem.yourvitality.resources.profile_error_invalid_number
import com.katarem.yourvitality.resources.profile_error_required
import com.katarem.yourvitality.resources.profile_error_weight_out_of_range
import com.katarem.yourvitality.resources.profile_goal_gain
import com.katarem.yourvitality.resources.profile_goal_lose
import com.katarem.yourvitality.resources.profile_goal_maintain
import com.katarem.yourvitality.resources.profile_sex_female
import com.katarem.yourvitality.resources.profile_sex_male
import org.jetbrains.compose.resources.StringResource

internal fun sexLabel(sex: Sex): StringResource =
    when (sex) {
        Sex.MALE -> Res.string.profile_sex_male
        Sex.FEMALE -> Res.string.profile_sex_female
    }

internal fun activityLevelLabel(activityLevel: ActivityLevel): StringResource =
    when (activityLevel) {
        ActivityLevel.SEDENTARY -> Res.string.profile_activity_sedentary
        ActivityLevel.LIGHT -> Res.string.profile_activity_light
        ActivityLevel.MODERATE -> Res.string.profile_activity_moderate
        ActivityLevel.ACTIVE -> Res.string.profile_activity_active
        ActivityLevel.VERY_ACTIVE -> Res.string.profile_activity_very_active
    }

internal fun goalLabel(goal: WeightGoal): StringResource =
    when (goal) {
        WeightGoal.LOSE -> Res.string.profile_goal_lose
        WeightGoal.MAINTAIN -> Res.string.profile_goal_maintain
        WeightGoal.GAIN -> Res.string.profile_goal_gain
    }

internal fun errorMessage(error: ProfileFieldError): StringResource =
    when (error) {
        ProfileFieldError.REQUIRED -> Res.string.profile_error_required
        ProfileFieldError.INVALID_DATE -> Res.string.profile_error_invalid_date
        ProfileFieldError.FUTURE_DATE -> Res.string.profile_error_future_date
        ProfileFieldError.AGE_OUT_OF_RANGE -> Res.string.profile_error_age_out_of_range
        ProfileFieldError.INVALID_NUMBER -> Res.string.profile_error_invalid_number
        ProfileFieldError.WEIGHT_OUT_OF_RANGE -> Res.string.profile_error_weight_out_of_range
        ProfileFieldError.HEIGHT_OUT_OF_RANGE -> Res.string.profile_error_height_out_of_range
    }

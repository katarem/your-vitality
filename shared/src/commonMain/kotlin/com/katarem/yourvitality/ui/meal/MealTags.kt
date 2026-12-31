package com.katarem.yourvitality.ui.meal

import com.katarem.yourvitality.domain.meal.MealType

/** Stable test tags of the meal log screens and the calorie summary, shared by the UI and its tests. */
object MealTags {
    const val DATE = "meal_date"
    const val PREVIOUS_DAY = "meal_previous_day"
    const val NEXT_DAY = "meal_next_day"
    const val LOG_STORAGE_ERROR = "meal_log_storage_error"

    const val SUMMARY = "meal_summary"
    const val CONSUMED = "meal_summary_consumed"
    const val TARGET = "meal_summary_target"
    const val BALANCE = "meal_summary_balance"
    const val PROFILE_PROMPT = "meal_summary_profile_prompt"
    const val SET_UP_PROFILE = "meal_summary_set_up_profile"
    const val ACTIVITY_BREAKDOWN = "meal_summary_activity_breakdown"

    const val NAME = "meal_editor_name"
    const val KCAL = "meal_editor_kcal"
    const val TYPE_ERROR = "meal_editor_type_error"
    const val SAVE = "meal_editor_save"
    const val CANCEL = "meal_editor_cancel"
    const val DELETE = "meal_editor_delete"
    const val DELETE_DIALOG = "meal_editor_delete_dialog"
    const val DELETE_CONFIRM = "meal_editor_delete_confirm"
    const val DELETE_CANCEL = "meal_editor_delete_cancel"
    const val EDITOR_STORAGE_ERROR = "meal_editor_storage_error"

    const val PHOTO_TAKE = "meal_photo_take"
    const val PHOTO_CHOOSE = "meal_photo_choose"
    const val PHOTO_RECOGNIZING = "meal_photo_recognizing"
    const val PHOTO_SUGGESTIONS = "meal_photo_suggestions"
    const val PHOTO_MESSAGE = "meal_photo_message"
    const val PHOTO_DISMISS = "meal_photo_dismiss"
    const val PHOTO_MODE_BASIC = "meal_photo_mode_basic"
    const val PHOTO_MODE_PRO = "meal_photo_mode_pro"
    const val PHOTO_PRO_REMOVE = "meal_photo_pro_remove"
    const val PRO_CONSENT_DIALOG = "meal_pro_consent_dialog"
    const val PRO_CONSENT_ACCEPT = "meal_pro_consent_accept"
    const val PRO_CONSENT_LATER = "meal_pro_consent_later"
    const val PRO_DOWNLOADING = "meal_pro_downloading"

    const val SEARCH_OPEN = "meal_search_open"
    const val SEARCH_CLOSE = "meal_search_close"
    const val SEARCH_QUERY = "meal_search_query"
    const val SEARCH_RESULTS = "meal_search_results"
    const val SEARCH_NO_RESULTS = "meal_search_no_results"
    const val SEARCH_BY_HAND = "meal_search_by_hand"

    /** `meal_group_lunch`: the card of a meal type in the day view, with its entries, subtotal and Add button. */
    fun group(mealType: MealType): String = "meal_group_${mealType.tagName()}"

    /** `meal_subtotal_lunch`: the kcal subtotal of a meal type in the day view. */
    fun subtotal(mealType: MealType): String = "meal_subtotal_${mealType.tagName()}"

    /** `meal_add_lunch`: the Add button of a meal type in the day view. */
    fun add(mealType: MealType): String = "meal_add_${mealType.tagName()}"

    /** `meal_entry_1`: an entry of the day view, which opens it in the form. */
    fun entry(entryId: Long): String = "meal_entry_$entryId"

    /** `meal_type_lunch`: the meal type option in the entry form. */
    fun type(mealType: MealType): String = "meal_type_${mealType.tagName()}"

    /** `meal_photo_suggestion_0`: a dish recognised in the photo, most likely first, which fills the form. */
    fun photoSuggestion(position: Int): String = "meal_photo_suggestion_$position"

    /** `meal_search_result_0`: a food found in the list, best match first, which fills the form. */
    fun searchResult(position: Int): String = "meal_search_result_$position"

    private fun MealType.tagName(): String = name.lowercase()
}

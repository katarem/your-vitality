package com.katarem.yourvitality.ui.update

/** Stable test tags of the updates section and prompt, shared by the UI and its tests. */
object UpdatesTags {
    const val SECTION = "updates_section"
    const val CHECK = "updates_check"
    const val UP_TO_DATE = "updates_up_to_date"
    const val MESSAGE = "updates_message"
    const val DOWNLOAD_PROGRESS = "updates_download_progress"
    const val PROMPT = "updates_prompt"
    const val PROMPT_VIEW = "updates_prompt_view"
    const val PROMPT_LATER = "updates_prompt_later"

    /** `updates_install_<versionCode>`. */
    fun install(versionCode: Long): String = "updates_install_$versionCode"
}

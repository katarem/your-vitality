package com.katarem.yourvitality.domain.meal

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * A food or drink logged on a calendar [date] (the user's day, not derived from [loggedAt], so it does not move
 * when the time zone changes). [loggedAt] is when the entry was first saved, used to keep the logging order.
 * An [id] of `0` marks an entry that has not been stored yet.
 */
data class MealEntry(
    val id: Long,
    val date: LocalDate,
    val mealType: MealType,
    val name: String,
    val kcal: Int,
    val loggedAt: Instant,
) {
    companion object {
        const val NEW_ENTRY_ID = 0L
    }
}

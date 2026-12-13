package com.katarem.yourvitality.data.meal

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A logged meal. [localDate] is the ISO-8601 calendar date (`yyyy-MM-dd`) the entry belongs to and
 * [mealType] the name of its `MealType` constant.
 */
@Entity(tableName = "meal_entries", indices = [Index(value = ["local_date"])])
data class MealEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "meal_type") val mealType: String,
    val name: String,
    val kcal: Int,
    @ColumnInfo(name = "logged_at_epoch_ms") val loggedAtEpochMs: Long,
)

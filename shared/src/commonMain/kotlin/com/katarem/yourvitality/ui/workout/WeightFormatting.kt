package com.katarem.yourvitality.ui.workout

/** Weight as shown and edited in the UI: always with `.` and without a trailing `.0` (60.0 -> "60", 62.5 -> "62.5"). */
internal fun formatWeightKg(kg: Double): String = if (kg % 1.0 == 0.0) kg.toLong().toString() else kg.toString()

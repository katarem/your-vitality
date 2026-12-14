package com.katarem.yourvitality.domain.food

/**
 * A photo of a meal picked by the user, by its platform URI. A [isTemporary] photo was taken with the camera only to
 * be recognised and is deleted once it has been read; other photos belong to the user and are never touched.
 */
data class FoodPhoto(
    val uri: String,
    val isTemporary: Boolean,
)

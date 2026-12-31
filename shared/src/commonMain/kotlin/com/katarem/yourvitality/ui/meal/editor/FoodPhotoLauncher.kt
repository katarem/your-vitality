package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.runtime.Composable
import com.katarem.yourvitality.domain.food.FoodPhoto

/** Opens the system's own photo picker or camera app, so the app needs no camera or storage permission. */
interface FoodPhotoLauncher {
    fun choosePhoto()

    fun takePhoto()
}

/**
 * Remembers a [FoodPhotoLauncher] that reports the picked or taken photo to [onPhoto]; cancelling reports nothing.
 * [onCameraUnavailable] is called when no camera app can take the photo.
 */
@Composable
expect fun rememberFoodPhotoLauncher(
    onPhoto: (FoodPhoto) -> Unit,
    onCameraUnavailable: () -> Unit,
): FoodPhotoLauncher

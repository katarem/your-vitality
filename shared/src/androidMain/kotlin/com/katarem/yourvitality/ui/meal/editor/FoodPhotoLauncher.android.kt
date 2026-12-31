package com.katarem.yourvitality.ui.meal.editor

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.katarem.yourvitality.domain.food.FoodPhoto
import java.io.File
import java.util.UUID

/** Directory under the app cache where the camera app saves the photo; shared through [FOOD_PHOTO_AUTHORITY_SUFFIX]. */
internal const val FOOD_PHOTO_DIRECTORY = "food_photos"

/** The FileProvider of `food_photo_paths.xml` is registered as `<applicationId>.foodphotos`. */
internal const val FOOD_PHOTO_AUTHORITY_SUFFIX = ".foodphotos"

/**
 * Picks with the system photo picker (a document picker before Android 11 without the picker module) and takes photos
 * with the camera app into the app cache, through a FileProvider URI the camera app may only write to for this photo.
 */
@Composable
actual fun rememberFoodPhotoLauncher(
    onPhoto: (FoodPhoto) -> Unit,
    onCameraUnavailable: () -> Unit,
): FoodPhotoLauncher {
    val context = LocalContext.current
    val currentOnPhoto by rememberUpdatedState(onPhoto)
    val currentOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)
    // Saved so the photo is still found when the activity was recreated while the camera app was open.
    var pendingCameraPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) currentOnPhoto(FoodPhoto(uri = uri.toString(), isTemporary = false))
        }
    val camera =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val uri = pendingCameraPhoto
            pendingCameraPhoto = null
            if (uri != null) {
                if (saved) {
                    currentOnPhoto(FoodPhoto(uri = uri, isTemporary = true))
                } else {
                    context.contentResolver.delete(Uri.parse(uri), null, null)
                }
            }
        }
    return remember(context, picker, camera) {
        object : FoodPhotoLauncher {
            override fun choosePhoto() {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }

            // No camera app is reported through onCameraUnavailable; there is nothing else to tell.
            @Suppress("SwallowedException")
            override fun takePhoto() {
                val uri = newCameraPhotoUri(context)
                try {
                    pendingCameraPhoto = uri.toString()
                    camera.launch(uri)
                } catch (error: ActivityNotFoundException) {
                    pendingCameraPhoto = null
                    context.contentResolver.delete(uri, null, null)
                    currentOnCameraUnavailable()
                }
            }
        }
    }
}

/**
 * A new, empty file for the camera app to write to. Photos left behind (the app was killed before recognising one)
 * are deleted first, so the directory never holds more than the photo being taken.
 */
private fun newCameraPhotoUri(context: Context): Uri {
    val directory = File(context.cacheDir, FOOD_PHOTO_DIRECTORY)
    directory.listFiles()?.forEach(File::delete)
    directory.mkdirs()
    val file = File(directory, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, context.packageName + FOOD_PHOTO_AUTHORITY_SUFFIX, file)
}

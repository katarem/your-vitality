package com.katarem.yourvitality.data.food

import com.katarem.yourvitality.resources.Res

/**
 * The image models inside the APK. A model that [takesRawPixels] has an input quantization that matches the pixel
 * bytes; for the others the pixels are quantized first.
 */
enum class BundledFoodModel(
    private val resourcePath: String,
    val inputSize: Int,
    val takesRawPixels: Boolean,
) {
    DISHES(BundledFoodCatalogs.DISH_MODEL_PATH, inputSize = 192, takesRawPixels = true),
    EVERYDAY_FOODS(BundledFoodCatalogs.EVERYDAY_MODEL_PATH, inputSize = 260, takesRawPixels = false),
    ;

    /** The path for `AssetManager.openFd`: Compose resource files are packaged as assets. */
    fun assetPath(): String {
        val uri = Res.getUri(resourcePath)
        require(uri.startsWith(ANDROID_ASSET_URI_PREFIX)) { "The food model is not an APK asset: $uri" }
        return uri.removePrefix(ANDROID_ASSET_URI_PREFIX)
    }

    private companion object {
        const val ANDROID_ASSET_URI_PREFIX = "file:///android_asset/"
    }
}

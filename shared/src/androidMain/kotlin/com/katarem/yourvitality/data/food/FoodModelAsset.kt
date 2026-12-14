package com.katarem.yourvitality.data.food

import com.katarem.yourvitality.resources.Res

/** Where the food model is inside the APK: Compose resource files are packaged as assets. */
object FoodModelAsset {
    private const val ANDROID_ASSET_URI_PREFIX = "file:///android_asset/"

    /** The asset path of [BundledDishCatalog.FOOD_MODEL_PATH], for `AssetManager.openFd`. */
    fun path(): String {
        val uri = Res.getUri(BundledDishCatalog.FOOD_MODEL_PATH)
        require(uri.startsWith(ANDROID_ASSET_URI_PREFIX)) { "The food model is not an APK asset: $uri" }
        return uri.removePrefix(ANDROID_ASSET_URI_PREFIX)
    }
}

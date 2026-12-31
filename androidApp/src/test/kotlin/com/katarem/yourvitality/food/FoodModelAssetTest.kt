package com.katarem.yourvitality.food

import com.katarem.yourvitality.data.food.BundledFoodModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

/** The paths LiteRT memory-maps the models from point at the bundled models inside the app's assets. */
@RunWith(RobolectricTestRunner::class)
class FoodModelAssetTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun modelAssetPathsOpenTheBundledModels() {
        assertOpens("aiy_food_v1.tflite", BundledFoodModel.DISHES)
        assertOpens("efficientnet_lite2_int8.tflite", BundledFoodModel.EVERYDAY_FOODS)
    }

    private fun assertOpens(
        fileName: String,
        model: BundledFoodModel,
    ) {
        val bundledModel =
            File(requireNotNull(System.getProperty("composeResources.directory")), "files/food/$fileName")

        val bytes =
            RuntimeEnvironment
                .getApplication()
                .assets
                .open(model.assetPath())
                .use { it.readBytes() }

        assertEquals(bundledModel.length(), bytes.size.toLong())
    }
}

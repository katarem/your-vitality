package com.katarem.yourvitality.food

import com.katarem.yourvitality.data.food.FoodModelAsset
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

/** The path LiteRT memory-maps the model from points at the bundled model inside the app's assets. */
@RunWith(RobolectricTestRunner::class)
class FoodModelAssetTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun modelAssetPathOpensTheBundledModel() {
        val bundledModel =
            File(requireNotNull(System.getProperty("composeResources.directory")), "files/food/aiy_food_v1.tflite")

        val bytes =
            RuntimeEnvironment
                .getApplication()
                .assets
                .open(FoodModelAsset.path())
                .use { it.readBytes() }

        assertEquals(bundledModel.length(), bytes.size.toLong())
    }
}

package com.katarem.yourvitality.data.food

import com.katarem.yourvitality.domain.food.FoodCatalog
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodSearch
import com.katarem.yourvitality.domain.food.FoodSearchProvider
import com.katarem.yourvitality.resources.Res
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The food catalogs shipped with the app, one per on-device model, each read once on first use. */
class BundledFoodCatalogs(
    private val ioDispatcher: CoroutineDispatcher,
) : FoodSearchProvider {
    private val dishes = BundledCatalog(DISHES_PATH)
    private val everydayFoods = BundledCatalog(EVERYDAY_FOODS_PATH)

    suspend fun dishes(): FoodCatalog = dishes.load()

    suspend fun everydayFoods(): FoodCatalog = everydayFoods.load()

    override suspend fun search(language: FoodNameLanguage): FoodSearch =
        withContext(ioDispatcher) {
            // Everyday foods are listed by hand with the most usual first; the dishes have no such order.
            val dishesByName = dishes().entries.map { it.food }.sortedBy { it.name(language) }
            FoodSearch(everydayFoods().entries.map { it.food } + dishesByName, language)
        }

    private inner class BundledCatalog(
        private val path: String,
    ) {
        private val mutex = Mutex()
        private var catalog: FoodCatalog? = null

        suspend fun load(): FoodCatalog =
            mutex.withLock {
                catalog ?: withContext(ioDispatcher) {
                    FoodCatalog.parse(Res.readBytes(path).decodeToString())
                }.also { catalog = it }
            }
    }

    companion object {
        /** The dishes of [DISH_MODEL_PATH], by class index. */
        const val DISHES_PATH = "files/food/dishes.tsv"

        /** Everyday foods and drinks missing from the dishes, some with the classes of [EVERYDAY_MODEL_PATH]. */
        const val EVERYDAY_FOODS_PATH = "files/food/everyday_foods.tsv"

        /** Google's AIY food classifier V1 (see ADR 0003). */
        const val DISH_MODEL_PATH = "files/food/aiy_food_v1.tflite"

        /** Google's EfficientNet-Lite2 image classifier (see ADR 0004). */
        const val EVERYDAY_MODEL_PATH = "files/food/efficientnet_lite2_int8.tflite"
    }
}

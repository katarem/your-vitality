package com.katarem.yourvitality.data.food

import com.katarem.yourvitality.domain.food.DishCatalog
import com.katarem.yourvitality.resources.Res
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The dish catalog shipped with the app, read once on first use. */
class BundledDishCatalog(
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private var catalog: DishCatalog? = null

    suspend fun load(): DishCatalog =
        mutex.withLock {
            catalog ?: withContext(ioDispatcher) {
                DishCatalog.parse(Res.readBytes(CATALOG_PATH).decodeToString())
            }.also { catalog = it }
        }

    companion object {
        /** The dishes of [FOOD_MODEL_PATH], by class index (see `dishes.tsv`). */
        const val CATALOG_PATH = "files/food/dishes.tsv"

        /** Google's AIY food classifier V1 (see ADR 0003). */
        const val FOOD_MODEL_PATH = "files/food/aiy_food_v1.tflite"
    }
}

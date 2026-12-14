package com.katarem.yourvitality.domain.food

import kotlinx.coroutines.CompletableDeferred

/** Answers every photo with [result]; a test may hold the answer back with [answer] to see the recognising state. */
class FakeFoodRecognizer(
    private val result: FoodRecognition = FoodRecognition.NothingRecognized,
) : FoodRecognizer {
    val recognizedPhotos = mutableListOf<FoodPhoto>()

    /** When set, recognising waits for it instead of answering with [result]. */
    var answer: CompletableDeferred<FoodRecognition>? = null

    override suspend fun recognize(photo: FoodPhoto): FoodRecognition {
        recognizedPhotos += photo
        return answer?.await() ?: result
    }
}

val paellaDish = Dish(classIndex = 1660, kcalPerServing = 550, englishName = "Paella", spanishName = "Paella")
val blackRiceDish =
    Dish(classIndex = 1176, kcalPerServing = 500, englishName = "Arròs negre", spanishName = "Arroz negro")
val applePieDish =
    Dish(classIndex = 233, kcalPerServing = 400, englishName = "Apple pie", spanishName = "Tarta de manzana")

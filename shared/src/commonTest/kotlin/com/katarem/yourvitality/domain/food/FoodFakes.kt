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

/** Searches [foods]; a test may hold the list back with [gate] to see the loading state. */
class FakeFoodSearchProvider(
    private val foods: List<Food> = emptyList(),
) : FoodSearchProvider {
    /** When set, reading the list waits for it. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun search(language: FoodNameLanguage): FoodSearch {
        gate?.await()
        return FoodSearch(foods, language)
    }
}

val paellaDish = Food(kcalPerServing = 550, englishName = "Paella", spanishName = "Paella")
val blackRiceDish = Food(kcalPerServing = 500, englishName = "Arròs negre", spanishName = "Arroz negro")
val applePieDish = Food(kcalPerServing = 400, englishName = "Apple pie", spanishName = "Tarta de manzana")
val milkCoffee = Food(kcalPerServing = 110, englishName = "Coffee with milk", spanishName = "Café con leche")
val blackCoffee = Food(kcalPerServing = 5, englishName = "Black coffee", spanishName = "Café solo")

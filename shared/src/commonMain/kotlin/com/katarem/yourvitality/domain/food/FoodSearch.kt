package com.katarem.yourvitality.domain.food

/** Prepares the search over every food the app knows. Main-safe. */
fun interface FoodSearchProvider {
    suspend fun search(language: FoodNameLanguage): FoodSearch
}

/** Finds [foods] by their name in [language], ignoring case, accents and punctuation. */
class FoodSearch(
    foods: List<Food>,
    val language: FoodNameLanguage,
) {
    private val indexedFoods: List<IndexedFood> =
        foods
            .distinctBy { it.name(language) to it.kcalPerServing }
            .map { IndexedFood(it, SearchText.normalize(it.name(language))) }
            .sortedBy { it.name }

    /**
     * The foods whose name contains every word of [query] in any order, best match first: the exact name, then names
     * with the same whole words, then names with words starting like them, then the rest; the
     * shortest name first among equals, as it has the least the user did not ask for. A blank query finds every
     * food, by name.
     */
    fun find(query: String): List<Food> {
        val normalizedQuery = SearchText.normalize(query)
        if (normalizedQuery.isEmpty()) return indexedFoods.map { it.food }
        val queryWords = normalizedQuery.split(' ')
        return indexedFoods
            .filter { indexed -> queryWords.all { it in indexed.name } }
            // Stable sort: equally good matches stay in alphabetical order.
            .sortedWith(
                compareBy(
                    { it.matchRank(normalizedQuery, queryWords) },
                    { !it.name.startsWith(normalizedQuery) },
                    { it.name.length },
                ),
            ).map { it.food }
    }

    private class IndexedFood(
        val food: Food,
        val name: String,
    ) {
        private val words = name.split(' ')

        fun matchRank(
            query: String,
            queryWords: List<String>,
        ): Int =
            when {
                name == query -> EXACT_NAME
                queryWords.all { it in words } -> WHOLE_WORDS
                queryWords.all { queryWord -> words.any { it.startsWith(queryWord) } } -> WORD_STARTS
                else -> INSIDE_WORDS
            }
    }

    private companion object {
        const val EXACT_NAME = 0
        const val WHOLE_WORDS = 1
        const val WORD_STARTS = 2
        const val INSIDE_WORDS = 3
    }
}

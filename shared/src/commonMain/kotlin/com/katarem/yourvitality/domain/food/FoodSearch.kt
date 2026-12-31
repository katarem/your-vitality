package com.katarem.yourvitality.domain.food

/** Prepares the search over every food the app knows. Main-safe. */
fun interface FoodSearchProvider {
    suspend fun search(language: FoodNameLanguage): FoodSearch
}

/**
 * Finds [foods], given with the most usual ones first, by their name or aliases in [language], ignoring case,
 * accents and punctuation.
 */
class FoodSearch(
    foods: List<Food>,
    val language: FoodNameLanguage,
) {
    private val indexedFoods: List<IndexedFood> =
        foods
            .distinctBy { it.name(language) to it.kcalPerServing }
            .map { food ->
                IndexedFood(
                    food = food,
                    name = SearchableName(food.name(language)),
                    aliases = food.aliases(language).map(::SearchableName),
                )
            }
    private val foodsByName: List<Food> = indexedFoods.sortedBy { it.name.text }.map { it.food }

    /**
     * The foods with every word of [query], in any order, in their name or in one of their aliases, best match first:
     * the exact name, then names with the same whole words, then names with words starting like them, then the rest;
     * the most usual food first among equals. A blank query finds every food, by name.
     */
    fun find(query: String): List<Food> {
        val normalizedQuery = SearchText.normalize(query)
        if (normalizedQuery.isEmpty()) return foodsByName
        return indexedFoods
            .mapNotNull { indexed -> indexed.matchRank(normalizedQuery)?.let { rank -> indexed to rank } }
            // Stable sort: equally good matches stay in the given order.
            .sortedWith(
                compareBy(
                    { (_, rank) -> rank },
                    { (indexed, _) -> !indexed.name.text.startsWith(normalizedQuery) },
                ),
            ).map { (indexed, _) -> indexed.food }
    }

    private class IndexedFood(
        val food: Food,
        val name: SearchableName,
        private val aliases: List<SearchableName>,
    ) {
        /** How well the best of the names matches, 0 being the best; `null` if none does. */
        fun matchRank(query: String): Int? = (aliases + name).mapNotNull { it.matchRank(query) }.minOrNull()
    }

    private class SearchableName(
        name: String,
    ) {
        val text = SearchText.normalize(name)
        private val words = text.split(' ')

        fun matchRank(query: String): Int? {
            val queryWords = query.split(' ')
            return when {
                text == query -> EXACT_NAME
                queryWords.all { it in words } -> WHOLE_WORDS
                queryWords.all { queryWord -> words.any { it.startsWith(queryWord) } } -> WORD_STARTS
                queryWords.all { it in text } -> INSIDE_WORDS
                else -> null
            }
        }
    }

    private companion object {
        const val EXACT_NAME = 0
        const val WHOLE_WORDS = 1
        const val WORD_STARTS = 2
        const val INSIDE_WORDS = 3
    }
}

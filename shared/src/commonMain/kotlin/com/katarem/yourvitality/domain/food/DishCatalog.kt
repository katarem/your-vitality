package com.katarem.yourvitality.domain.food

/**
 * The dishes of the on-device food model by class index. Classes without a dish (the background class and classes
 * the model has no name for) are never suggested.
 */
class DishCatalog(
    dishes: List<Dish>,
) {
    private val dishesByClassIndex: Map<Int, Dish> = dishes.associateBy { it.classIndex }

    init {
        require(dishesByClassIndex.size == dishes.size) { "Duplicated class index in the dish catalog" }
    }

    val size: Int
        get() = dishesByClassIndex.size

    operator fun get(classIndex: Int): Dish? = dishesByClassIndex[classIndex]

    companion object {
        private const val COLUMNS = 5
        private const val COMMENT_PREFIX = "#"

        /**
         * Parses the tab-separated catalog: class index, Knowledge Graph id, kcal per serving, English name and Spanish
         * name. Blank lines and lines starting with `#` are skipped; a malformed line fails with its line number.
         */
        fun parse(text: String): DishCatalog =
            DishCatalog(
                text
                    .lines()
                    .withIndex()
                    .filter { (_, line) -> line.isNotBlank() && !line.startsWith(COMMENT_PREFIX) }
                    .map { (index, line) -> parseLine(line, lineNumber = index + 1) },
            )

        private fun parseLine(
            line: String,
            lineNumber: Int,
        ): Dish {
            val columns = line.split('\t')
            require(columns.size == COLUMNS) { "Dish catalog line $lineNumber has ${columns.size} columns" }
            // Column 1 is the model's Knowledge Graph id, kept in the file to check it against the model.
            return Dish(
                classIndex = requireNotNull(columns[0].toIntOrNull()) { "Bad class index on line $lineNumber" },
                kcalPerServing = requireNotNull(columns[2].toIntOrNull()) { "Bad kcal on line $lineNumber" },
                englishName = columns[3].also { require(it.isNotBlank()) { "No English name on line $lineNumber" } },
                spanishName = columns[4].also { require(it.isNotBlank()) { "No Spanish name on line $lineNumber" } },
            )
        }
    }
}

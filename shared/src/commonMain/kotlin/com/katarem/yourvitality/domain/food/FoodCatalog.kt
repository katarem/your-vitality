package com.katarem.yourvitality.domain.food

/** The foods the output of one on-device model stands for, in catalog order. */
class FoodCatalog(
    val entries: List<Entry>,
) {
    /**
     * A [food] and the model classes that show it. Several classes may show the same food (a coffee is an "espresso",
     * a "cup" or a "coffee mug") and several foods may share their classes when the model cannot tell them apart.
     * A food without classes can only be found by searching.
     */
    data class Entry(
        val food: Food,
        val classIndexes: Set<Int>,
    )

    companion object {
        private const val COLUMNS = 5
        private const val COMMENT_PREFIX = "#"
        private const val NO_CLASSES = "-"

        /**
         * Parses a tab-separated catalog: comma-separated class indexes (or `-`), the model's own ids or labels for
         * them, kcal per serving, English name and Spanish name. Blank lines and lines starting with `#` are skipped; a
         * malformed line fails with its line number.
         */
        fun parse(text: String): FoodCatalog =
            FoodCatalog(
                text
                    .lines()
                    .withIndex()
                    .filter { (_, line) -> line.isNotBlank() && !line.startsWith(COMMENT_PREFIX) }
                    .map { (index, line) -> parseLine(line, lineNumber = index + 1) },
            )

        private fun parseLine(
            line: String,
            lineNumber: Int,
        ): Entry {
            val columns = line.split('\t')
            require(columns.size == COLUMNS) { "Food catalog line $lineNumber has ${columns.size} columns" }
            // Column 1 is only kept in the file to check it against the model.
            return Entry(
                classIndexes = parseClassIndexes(columns[0], lineNumber),
                food =
                    Food(
                        kcalPerServing =
                            requireNotNull(columns[2].toIntOrNull()) { "Bad kcal on line $lineNumber" },
                        englishName =
                            columns[3].also { require(it.isNotBlank()) { "No English name on line $lineNumber" } },
                        spanishName =
                            columns[4].also { require(it.isNotBlank()) { "No Spanish name on line $lineNumber" } },
                    ),
            )
        }

        private fun parseClassIndexes(
            column: String,
            lineNumber: Int,
        ): Set<Int> =
            if (column == NO_CLASSES) {
                emptySet()
            } else {
                column
                    .split(',')
                    .map { requireNotNull(it.toIntOrNull()) { "Bad class index on line $lineNumber" } }
                    .toSet()
            }
    }
}

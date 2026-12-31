package com.katarem.yourvitality.domain.food.pro

import com.katarem.yourvitality.domain.food.Food
import com.katarem.yourvitality.domain.food.FoodSearch
import com.katarem.yourvitality.domain.food.FoodSuggestion
import kotlin.math.roundToInt

/**
 * Reads the answer of the Pro model, one food per line as `name | size`, and turns it into suggestions. The model is
 * asked for English names, which the food list is searched by; the calories of a food are those of a typical serving
 * scaled by the size the model gives.
 */
object ProFoodAnswer {
    /**
     * Asks for at most [MAX_FOODS] foods in the format [parse] reads. The examples are names of the food list, so the
     * model answers with names that [FoodSearch] finds. Checked on the Gemma model with coffee and other
     * photos (see ADR 0005).
     */
    const val PROMPT: String =
        "Look at this photo of a meal or a drink. List the foods or drinks you see, at most three, one per line, " +
            "in the form: name | size. The name must be the common English name of the food or drink, for example " +
            "Coffee with milk, Black coffee, Cappuccino, Orange juice, Pizza, Croissant, Grilled prawns. " +
            "The size is small, typical or large. Write only those lines."

    const val MAX_FOODS = 3

    /**
     * The lines of [answer] that name a food. A line without a size is a typical serving; a size that is not one of the
     * three is typical too. Blank lines and duplicates are dropped.
     */
    fun parse(answer: String): List<FoodLine> =
        answer
            .lineSequence()
            .map { it.trim().trimStart('-', '*', '•', ' ') }
            .filter { it.isNotEmpty() }
            .map { line ->
                val parts = line.split('|', limit = 2).map { it.trim() }
                FoodLine(
                    name = parts[0].trimEnd('.'),
                    portion = parts.getOrNull(1)?.let(PortionSize::fromWord) ?: PortionSize.TYPICAL,
                )
            }.filter { it.name.isNotEmpty() }
            .distinctBy { it.name.lowercase() }
            .take(MAX_FOODS)
            .toList()

    /** One food the model named, with its [portion]. */
    data class FoodLine(
        val name: String,
        val portion: PortionSize,
    )

    /**
     * The foods of [lines] found in [search], most likely first, each with the calories of its serving scaled by the
     * portion. Lines the food list does not know are left out.
     */
    fun toSuggestions(
        lines: List<FoodLine>,
        search: FoodSearch,
    ): List<FoodSuggestion> =
        lines
            .mapNotNull { line ->
                search.find(line.name).firstOrNull()?.let { food ->
                    FoodSuggestion(food = food.scaledBy(line.portion), confidence = CONFIDENCE_OF_A_NAMED_FOOD)
                }
            }.distinctBy { it.food.englishName }

    private fun Food.scaledBy(portion: PortionSize): Food =
        copy(kcalPerServing = (kcalPerServing * portion.factor).roundToInt())

    /** The model names a food rather than giving a probability, so every named food counts as fully recognised. */
    private const val CONFIDENCE_OF_A_NAMED_FOOD = 1f
}

/** How much of a typical serving the model says the photo shows. */
enum class PortionSize(
    val factor: Double,
) {
    SMALL(SMALL_FACTOR),
    TYPICAL(TYPICAL_FACTOR),
    LARGE(LARGE_FACTOR),
    ;

    companion object {
        /** The size for a word such as `small`, ignoring case; `null` for any other word. */
        fun fromWord(word: String): PortionSize? =
            when (word.trim().lowercase()) {
                "small" -> SMALL
                "typical" -> TYPICAL
                "large" -> LARGE
                else -> null
            }
    }
}

private const val SMALL_FACTOR = 0.75
private const val TYPICAL_FACTOR = 1.0
private const val LARGE_FACTOR = 1.5

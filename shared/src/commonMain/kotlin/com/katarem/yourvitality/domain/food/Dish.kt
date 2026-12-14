package com.katarem.yourvitality.domain.food

/**
 * A dish the on-device food model can recognise: its [classIndex] in the model output, an approximate
 * [kcalPerServing] for a typical serving and its name in each language the app supports.
 */
data class Dish(
    val classIndex: Int,
    val kcalPerServing: Int,
    val englishName: String,
    val spanishName: String,
) {
    fun name(language: DishNameLanguage): String =
        when (language) {
            DishNameLanguage.ENGLISH -> englishName
            DishNameLanguage.SPANISH -> spanishName
        }
}

/** Languages the dish names are available in. */
enum class DishNameLanguage(
    val tag: String,
) {
    ENGLISH("en"),
    SPANISH("es"),
    ;

    companion object {
        /** The language for a BCP 47 language [tag] such as `es`; English for any other language. */
        fun fromTag(tag: String): DishNameLanguage = entries.firstOrNull { it.tag == tag } ?: ENGLISH
    }
}

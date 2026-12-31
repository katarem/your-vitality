package com.katarem.yourvitality.domain.food

/**
 * A food or drink the user can log without typing it: an approximate [kcalPerServing] for a typical serving and its
 * name in each language the app supports.
 */
data class Food(
    val kcalPerServing: Int,
    val englishName: String,
    val spanishName: String,
) {
    fun name(language: FoodNameLanguage): String =
        when (language) {
            FoodNameLanguage.ENGLISH -> englishName
            FoodNameLanguage.SPANISH -> spanishName
        }
}

/** Languages the food names are available in. */
enum class FoodNameLanguage(
    val tag: String,
) {
    ENGLISH("en"),
    SPANISH("es"),
    ;

    companion object {
        /** The language for a BCP 47 language [tag] such as `es`; English for any other language. */
        fun fromTag(tag: String): FoodNameLanguage = entries.firstOrNull { it.tag == tag } ?: ENGLISH
    }
}

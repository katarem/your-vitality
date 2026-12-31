package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.domain.food.Food
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Preview
@Composable
private fun FoodSearchResultsPreview() {
    FoodSearchPreview(
        query = "caf",
        results =
            persistentListOf(
                Food(110, "Coffee with milk", "Café con leche"),
                Food(35, "Cortado coffee", "Café cortado"),
                Food(5, "Black coffee", "Café solo"),
            ),
    )
}

@Preview
@Composable
private fun FoodSearchNoResultsDarkPreview() {
    FoodSearchPreview(query = "Lola's stew", results = persistentListOf(), darkTheme = true)
}

@Preview
@Composable
private fun FoodSearchLoadingPreview() {
    FoodSearchPreview(query = "", results = null)
}

@Composable
private fun FoodSearchPreview(
    query: String,
    results: ImmutableList<Food>?,
    darkTheme: Boolean = false,
) {
    YourVitalityTheme(darkTheme = darkTheme) {
        FoodSearchContent(
            state = FoodSearchUiState(language = FoodNameLanguage.SPANISH, query = query, results = results),
            onEvent = {},
        )
    }
}

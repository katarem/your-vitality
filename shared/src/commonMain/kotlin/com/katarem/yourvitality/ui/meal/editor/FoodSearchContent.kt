package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.food.Food
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_arrow_back
import com.katarem.yourvitality.resources.meal_search_by_hand
import com.katarem.yourvitality.resources.meal_search_close
import com.katarem.yourvitality.resources.meal_search_no_results
import com.katarem.yourvitality.resources.meal_search_query_label
import com.katarem.yourvitality.resources.meal_search_result_details
import com.katarem.yourvitality.resources.meal_search_title
import com.katarem.yourvitality.ui.meal.MealTags
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Searches the food list in place of the form; picking a food goes back to the form filled with it. */
@Composable
internal fun FoodSearchContent(
    state: FoodSearchUiState,
    modifier: Modifier = Modifier,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { SearchTopBar(onEvent) },
        // The app scaffold around this screen already consumes the navigation bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
        ) {
            QueryField(query = state.query, onEvent = onEvent)
            val results = state.results
            when {
                results == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                results.isEmpty() -> {
                    NoResults(query = state.query, onEvent = onEvent)
                }

                else -> {
                    ResultList(query = state.query, results = results, language = state.language, onEvent = onEvent)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(onEvent: (MealEntryEditorEvent) -> Unit) {
    TopAppBar(
        title = { Text(stringResource(Res.string.meal_search_title)) },
        navigationIcon = {
            IconButton(
                onClick = { onEvent(MealEntryEditorEvent.FoodSearchClosed) },
                modifier = Modifier.testTag(MealTags.SEARCH_CLOSE),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = stringResource(Res.string.meal_search_close),
                )
            }
        },
    )
}

@Composable
private fun QueryField(
    query: String,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    OutlinedTextField(
        value = query,
        onValueChange = { onEvent(MealEntryEditorEvent.FoodSearchQueryChanged(it)) },
        label = { Text(stringResource(Res.string.meal_search_query_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .focusRequester(focusRequester)
                .testTag(MealTags.SEARCH_QUERY),
    )
}

@Composable
private fun ResultList(
    query: String,
    results: ImmutableList<Food>,
    language: FoodNameLanguage,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    val listState = rememberLazyListState()
    // The keyed list would otherwise stay on the item it showed first, hiding better matches above it.
    LaunchedEffect(query) { listState.scrollToItem(0) }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().testTag(MealTags.SEARCH_RESULTS)) {
        itemsIndexed(
            items = results,
            // The search never returns two foods with the same name and kcal.
            key = { _, food -> "${food.name(language)}/${food.kcalPerServing}" },
        ) { position, food ->
            val name = food.name(language)
            ListItem(
                supportingContent = {
                    Text(stringResource(Res.string.meal_search_result_details, food.kcalPerServing))
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag(MealTags.searchResult(position))
                        .clickable { onEvent(MealEntryEditorEvent.FoodChosen(food = food, name = name)) },
            ) {
                Text(name)
            }
        }
    }
}

@Composable
private fun NoResults(
    query: String,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(MealTags.SEARCH_NO_RESULTS),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(Res.string.meal_search_no_results, query.trim()))
        Button(
            onClick = { onEvent(MealEntryEditorEvent.SearchedFoodNamedByHand) },
            modifier = Modifier.testTag(MealTags.SEARCH_BY_HAND),
        ) {
            Text(stringResource(Res.string.meal_search_by_hand))
        }
    }
}

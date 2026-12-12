package com.katarem.yourvitality.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Placeholder home screen state holder. It only fixes the UDF pattern
 * (single immutable [StateFlow]); product data arrives in later iterations.
 */
class HomeViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()
}

package com.carburetor.app.feature.history

import androidx.compose.runtime.Immutable
import com.carburetor.app.core.model.LoggedMeal

@Immutable
data class MealHistoryItem(
  val meal: LoggedMeal,
  val isActive: Boolean,
  val formattedTime: String,
  val formattedRelativeTime: String,
)

@Immutable
sealed interface HistoryUiState {
  data object Loading : HistoryUiState

  data class Success(
    val meals: List<MealHistoryItem>,
    val searchQuery: String = "",
  ) : HistoryUiState

  data class Error(val throwable: Throwable) : HistoryUiState
}

package com.carburetor.app.feature.history

sealed interface HistoryAction {
  data class UpdateSearchQuery(val query: String) : HistoryAction
  data object ClearSearchQuery : HistoryAction
  data object ClearAllMeals : HistoryAction
}


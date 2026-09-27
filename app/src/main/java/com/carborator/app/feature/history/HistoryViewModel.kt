package com.carburetor.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.MealRepository
import com.carburetor.app.core.model.LoggedMeal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HistoryViewModel(
  private val mealRepository: MealRepository,
  private val dispatcherProvider: DispatcherProvider,
  private val clock: () -> Instant = { Instant.now() },
  private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery

  val uiState: StateFlow<HistoryUiState> = _searchQuery
    .debounce { query -> if (query.isEmpty()) 0L else 150L }
    .flatMapLatest { query ->
      val mealsFlow = if (query.isBlank()) {
        mealRepository.getAllMeals()
      } else {
        mealRepository.searchMealsByNameAndLocation(query.trim())
      }
      mealsFlow.map { meals ->
        val now = clock()
        val items = meals.map { meal ->
          toMealHistoryItem(meal, now)
        }
        HistoryUiState.Success(
          meals = items,
          searchQuery = query,
        ) as HistoryUiState
      }
    }
    .catch { emit(HistoryUiState.Error(it)) }
    .flowOn(dispatcherProvider.io)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = HistoryUiState.Loading,
    )

  fun handleAction(action: HistoryAction) {
    when (action) {
      is HistoryAction.UpdateSearchQuery -> {
        _searchQuery.value = action.query
      }
      is HistoryAction.ClearSearchQuery -> {
        _searchQuery.value = ""
      }
      is HistoryAction.ClearAllMeals -> {
        clearAllMeals()
      }
    }
  }

  fun clearAllMeals() {
    viewModelScope.launch(dispatcherProvider.io) {
      mealRepository.clearAllMeals()
    }
  }


  private fun toMealHistoryItem(meal: LoggedMeal, now: Instant): MealHistoryItem {
    val duration = Duration.between(meal.timestamp, now).abs()
    val isActive = duration.toHours() < 12

    val relativeTime = when {
      duration.toMinutes() < 1 -> "just now"
      duration.toHours() < 1 -> "${duration.toMinutes()}m ago"
      duration.toDays() < 1 -> "${duration.toHours()}h ago"
      duration.toDays() == 1L -> "yesterday"
      else -> "${duration.toDays()}d ago"
    }

    val mealLocalDate = meal.timestamp.atZone(zoneId).toLocalDate()
    val today = LocalDate.now(zoneId)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(zoneId)
    val formattedTime = when (mealLocalDate) {
      today -> "Today, ${timeFormatter.format(meal.timestamp)}"
      today.minusDays(1) -> "Yesterday, ${timeFormatter.format(meal.timestamp)}"
      else -> {
        val dateFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(zoneId)
        dateFormatter.format(meal.timestamp)
      }
    }

    return MealHistoryItem(
      meal = meal,
      isActive = isActive,
      formattedTime = formattedTime,
      formattedRelativeTime = relativeTime,
    )
  }

  companion object {
    fun provideFactory(
      repository: MealRepository,
      dispatcherProvider: DispatcherProvider = com.carburetor.app.core.common.DefaultDispatcherProvider(),
    ): androidx.lifecycle.ViewModelProvider.Factory = object : androidx.lifecycle.ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return HistoryViewModel(repository, dispatcherProvider) as T
      }
    }
  }
}

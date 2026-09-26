package com.carburetor.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.carburetor.app.core.common.DefaultDispatcherProvider
import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.MealRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel(
  private val mealRepository: MealRepository,
  private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider(),
) : ViewModel() {

  private val _showClearSuccessMessage = MutableStateFlow(false)

  val uiState: StateFlow<MainScreenUiState> =
    combine(
      mealRepository.getAllMeals(),
      _showClearSuccessMessage,
    ) { meals, showSuccess ->
      MainScreenUiState.Success(
        mealCount = meals.size,
        showClearSuccessMessage = showSuccess,
      )
    }
      .catch<MainScreenUiState> { emit(MainScreenUiState.Error(it)) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainScreenUiState.Loading,
      )

  fun clearAllMeals() {
    viewModelScope.launch(dispatcherProvider.io) {
      mealRepository.clearAllMeals()
      _showClearSuccessMessage.value = true
    }
  }

  fun onClearSuccessMessageDismissed() {
    _showClearSuccessMessage.value = false
  }

  companion object {
    fun provideFactory(
      mealRepository: MealRepository,
      dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider(),
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MainScreenViewModel(mealRepository, dispatcherProvider) as T
        }
      }
  }
}

sealed interface MainScreenUiState {
  data object Loading : MainScreenUiState

  data class Error(val throwable: Throwable) : MainScreenUiState

  data class Success(
    val mealCount: Int,
    val showClearSuccessMessage: Boolean = false,
  ) : MainScreenUiState
}

package com.carburetor.app

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.carburetor.app.feature.history.HistoryRoute
import com.carburetor.app.feature.meallog.LogMeal
import com.carburetor.app.feature.meallog.LogMealRoute
import com.carburetor.app.feature.mealinfo.MealInfoRoute

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(History)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryDecorators = listOf(
      rememberSaveableStateHolderNavEntryDecorator(),
      rememberViewModelStoreNavEntryDecorator(),
    ),
    entryProvider =
      entryProvider {
        entry<History> {
          HistoryRoute(
            onLogMealClick = { backStack.add(LogMeal) },
            onMealClick = { mealId -> backStack.add(MealInfo(mealId)) },
          )
        }
        entry<MealInfo> { key ->
          MealInfoRoute(
            mealId = key.mealId,
            onBack = { backStack.removeLastOrNull() },
            onNavigateHome = {
              while (backStack.size > 1) {
                backStack.removeLastOrNull()
              }
            },
            onNavigateToMeal = { otherMealId -> backStack.add(MealInfo(otherMealId)) },
            onMealDeleted = { backStack.removeLastOrNull() },
          )
        }
        entry<LogMeal> {
          LogMealRoute(
            onBack = { backStack.removeLastOrNull() },
            onMealSaved = { backStack.removeLastOrNull() },
          )
        }
      },
  )
}

package com.carburetor.app.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carburetor.app.CarburetorApplication
import com.carburetor.app.R
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.theme.BrandAmber
import com.carburetor.app.theme.BrandCharcoalDark
import com.carburetor.app.theme.CarburetorTheme
import java.time.Instant

@Composable
fun HistoryRoute(
  onLogMealClick: () -> Unit,
  onMealClick: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: HistoryViewModel = viewModel(
    factory = HistoryViewModel.provideFactory(
      (LocalContext.current.applicationContext as CarburetorApplication).container.mealRepository
    )
  ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  HistoryScreen(
    uiState = uiState,
    searchQuery = searchQuery,
    onAction = viewModel::handleAction,
    onLogMealClick = onLogMealClick,
    onMealClick = onMealClick,
    modifier = modifier.fillMaxSize().safeDrawingPadding(),
  )
}

@Composable
fun HistoryScreen(
  uiState: HistoryUiState,
  searchQuery: String,
  onAction: (HistoryAction) -> Unit,
  onLogMealClick: () -> Unit,
  onMealClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showNukeDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val cleanSuccessMessage = stringResource(R.string.clean_database_success)

  Scaffold(
    modifier = modifier,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      HistoryTopSection(
        searchQuery = searchQuery,
        onSearchQueryChange = { onAction(HistoryAction.UpdateSearchQuery(it)) },
        onClearSearch = { onAction(HistoryAction.ClearSearchQuery) },
        onNukeClick = { showNukeDialog = true },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onLogMealClick,
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        text = {
          Text(
            text = stringResource(R.string.history_log_meal_button),
            fontWeight = FontWeight.Bold,
          )
        },
        containerColor = BrandAmber,
        contentColor = BrandCharcoalDark,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
      )
    },
  ) { paddingValues ->
    if (showNukeDialog) {
      AlertDialog(
        onDismissRequest = { showNukeDialog = false },
        title = { Text(text = stringResource(R.string.clean_database_dialog_title)) },
        text = { Text(text = stringResource(R.string.clean_database_dialog_message)) },
        confirmButton = {
          TextButton(
            onClick = {
              showNukeDialog = false
              onAction(HistoryAction.ClearAllMeals)
              coroutineScope.launch {
                snackbarHostState.showSnackbar(
                  message = cleanSuccessMessage
                )
              }
            },

            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          ) {
            Text(stringResource(R.string.clean_database_confirm))
          }
        },
        dismissButton = {
          TextButton(onClick = { showNukeDialog = false }) {
            Text(stringResource(R.string.clean_database_cancel))
          }
        },
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues),
    ) {
      when (uiState) {
        HistoryUiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandAmber)
          }
        }

        is HistoryUiState.Error -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = uiState.throwable.message ?: "An unexpected error occurred",
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodyLarge,
              textAlign = TextAlign.Center,
            )
          }
        }

        is HistoryUiState.Success -> {
          if (uiState.meals.isEmpty()) {
            HistoryEmptyState(
              isSearching = uiState.searchQuery.isNotBlank(),
              searchQuery = uiState.searchQuery,
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(
                items = uiState.meals,
                key = { it.meal.id },
              ) { item ->
                MealHistoryCard(
                  item = item,
                  onClick = { onMealClick(item.meal.id) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HistoryTopSection(
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onClearSearch: () -> Unit,
  onNukeClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        painter = painterResource(R.drawable.ic_carburetor_logo),
        contentDescription = stringResource(R.string.main_brand_logo_cd),
        modifier = Modifier.size(44.dp),
      )
      IconButton(onClick = onNukeClick) {
        Icon(
          imageVector = Icons.Default.Delete,
          contentDescription = stringResource(R.string.clean_database_dialog_title),
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchQueryChange,
      modifier = Modifier.fillMaxWidth(),
      placeholder = {
        Text(
          text = stringResource(R.string.history_search_hint),
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Default.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = onClearSearch) {
            Icon(
              imageVector = Icons.Default.Clear,
              contentDescription = stringResource(R.string.history_search_clear_cd),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BrandAmber,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
      ),
    )
  }
}

@Composable
fun MealHistoryCard(
  item: MealHistoryItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor = if (item.isActive) {
    BrandAmber.copy(alpha = 0.85f)
  } else {
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
  }

  val containerColor = if (item.isActive) {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  } else {
    MaterialTheme.colorScheme.surface
  }

  OutlinedCard(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(if (item.isActive) 1.5.dp else 1.dp, borderColor),
    colors = CardDefaults.outlinedCardColors(containerColor = containerColor),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (item.isActive) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = BrandAmber.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.6f)),
          ) {
            Text(
              text = stringResource(R.string.history_active_badge),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = BrandAmber,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }

          Text(
            text = stringResource(R.string.history_logged_relative_time, item.formattedRelativeTime),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = item.meal.name,
            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Place,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = BrandAmber,
            )
            Text(
              text = item.meal.locationName,
              style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (item.meal.extendedBolus != null) {
            val bolus = item.meal.extendedBolus
            val hours = bolus.durationMinutes / 60
            val minutes = bolus.durationMinutes % 60
            val durationText = if (minutes == 0) {
              stringResource(R.string.history_extended_bolus_duration_hours, hours)
            } else {
              stringResource(R.string.history_extended_bolus_duration_hours_mins, hours, minutes)
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
              modifier = Modifier.padding(top = 4.dp),
            ) {
              Text(
                text = stringResource(
                  R.string.history_extended_bolus_badge,
                  bolus.nowPercentage,
                  bolus.extendedPercentage,
                  durationText,
                ),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(12.dp))


        // Carbs Badge
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = stringResource(R.string.history_carbs_display, item.meal.carbsGrams),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.log_meal_unit_grams),
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = item.formattedTime,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!item.isActive) {
          Text(
            text = item.formattedRelativeTime,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
          )
        }
      }
    }
  }
}

@Composable
private fun HistoryEmptyState(
  isSearching: Boolean,
  searchQuery: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isSearching) {
        Text(
          text = stringResource(R.string.history_no_search_results, searchQuery),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
      } else {
        Text(
          text = stringResource(R.string.history_empty_title),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.history_empty_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Preview(name = "History Screen - Light Theme", showBackground = true)
@Composable
fun HistoryScreenPreview() {
  CarburetorTheme {
    HistoryScreen(
      uiState = HistoryUiState.Success(
        meals = listOf(
          MealHistoryItem(
            meal = LoggedMeal(
              id = "1",
              locationName = "Sweetgreen",
              name = "Grilled Salmon & Quinoa",
              carbsGrams = 45,
              timestamp = Instant.now(),
            ),
            isActive = true,
            formattedTime = "Today, 12:45",
            formattedRelativeTime = "2h ago",
          ),
          MealHistoryItem(
            meal = LoggedMeal(
              id = "2",
              locationName = "Falafel Corner",
              name = "Chicken Shawarma Plate",
              carbsGrams = 58,
              timestamp = Instant.now(),
              extendedBolus = com.carburetor.app.core.model.ExtendedBolus(
                nowPercentage = 60,
                extendedPercentage = 40,
                durationMinutes = 120,
              ),
            ),
            isActive = false,
            formattedTime = "Yesterday, 20:15",
            formattedRelativeTime = "yesterday",
          ),

        )
      ),
      searchQuery = "",
      onAction = {},
      onLogMealClick = {},
      onMealClick = {},
    )
  }
}

@Preview(name = "History Screen - Dark Theme", showBackground = true)
@Composable
fun HistoryScreenDarkPreview() {
  CarburetorTheme(darkTheme = true) {
    HistoryScreen(
      uiState = HistoryUiState.Success(
        meals = listOf(
          MealHistoryItem(
            meal = LoggedMeal(
              id = "1",
              locationName = "Sweetgreen",
              name = "Grilled Salmon & Quinoa",
              carbsGrams = 45,
              timestamp = Instant.now(),
            ),
            isActive = true,
            formattedTime = "Today, 12:45",
            formattedRelativeTime = "2h ago",
          ),
        )
      ),
      searchQuery = "",
      onAction = {},
      onLogMealClick = {},
      onMealClick = {},
    )
  }
}

@Preview(name = "History Screen - RTL (Hebrew)", showBackground = true, locale = "iw")
@Composable
fun HistoryScreenRtlPreview() {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    CarburetorTheme {
      HistoryScreen(
        uiState = HistoryUiState.Success(
          meals = listOf(
            MealHistoryItem(
              meal = LoggedMeal(
                id = "1",
                locationName = "בית",
                name = "אורז עם חזה עוף",
                carbsGrams = 42,
                timestamp = Instant.now(),
              ),
              isActive = true,
              formattedTime = "היום, 12:45",
              formattedRelativeTime = "לפני שעתיים",
            ),
          )
        ),
        searchQuery = "",
        onAction = {},
        onLogMealClick = {},
        onMealClick = {},
      )
    }
  }
}

@Preview(name = "History Screen - Empty State", showBackground = true)
@Composable
fun HistoryScreenEmptyPreview() {
  CarburetorTheme {
    HistoryScreen(
      uiState = HistoryUiState.Success(meals = emptyList()),
      searchQuery = "",
      onAction = {},
      onLogMealClick = {},
      onMealClick = {},
    )
  }
}

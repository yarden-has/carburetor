package com.carburetor.app.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.carburetor.app.CarburetorApplication
import com.carburetor.app.R
import com.carburetor.app.feature.meallog.LogMeal
import com.carburetor.app.theme.BrandAmber
import com.carburetor.app.theme.CarburetorTheme

@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel(
    factory = MainScreenViewModel.provideFactory(
      (LocalContext.current.applicationContext as CarburetorApplication).container.mealRepository
    )
  ),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  MainScreenContent(
    uiState = state,
    onItemClick = onItemClick,
    onClearDatabase = viewModel::clearAllMeals,
    onDismissClearMessage = viewModel::onClearSuccessMessageDismissed,
    modifier = modifier,
  )
}

@Composable
internal fun MainScreenContent(
  uiState: MainScreenUiState,
  onItemClick: (NavKey) -> Unit,
  onClearDatabase: () -> Unit,
  onDismissClearMessage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showConfirmDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  val successMessage = stringResource(R.string.clean_database_success)
  val showSuccess = (uiState as? MainScreenUiState.Success)?.showClearSuccessMessage == true

  LaunchedEffect(showSuccess) {
    if (showSuccess) {
      snackbarHostState.showSnackbar(successMessage)
      onDismissClearMessage()
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    modifier = modifier,
  ) { paddingValues ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      MainScreenBrandHeader()

      when (uiState) {
        MainScreenUiState.Loading -> {
          // Loading state
        }
        is MainScreenUiState.Error -> {
          Text(
            text = "Error loading data: ${uiState.throwable.message}",
            color = MaterialTheme.colorScheme.error,
          )
        }
        is MainScreenUiState.Success -> {
          Text(
            text = stringResource(R.string.main_logged_meals_count, uiState.mealCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Button(
        onClick = { onItemClick(LogMeal) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(text = stringResource(R.string.log_meal_title))
      }

      OutlinedButton(
        onClick = { showConfirmDialog = true },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = MaterialTheme.colorScheme.error,
        ),
      ) {
        Text(text = stringResource(R.string.clean_database_button))
      }
    }
  }

  if (showConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showConfirmDialog = false },
      title = { Text(text = stringResource(R.string.clean_database_dialog_title)) },
      text = { Text(text = stringResource(R.string.clean_database_dialog_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            showConfirmDialog = false
            onClearDatabase()
          },
          colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
          ),
        ) {
          Text(text = stringResource(R.string.clean_database_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmDialog = false }) {
          Text(text = stringResource(R.string.clean_database_cancel))
        }
      },
    )
  }
}

@Composable
fun MainScreenBrandHeader(
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Image(
        painter = painterResource(R.drawable.ic_carburetor_logo),
        contentDescription = stringResource(R.string.main_brand_logo_cd),
        modifier = Modifier.size(52.dp),
      )

      Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.app_name).uppercase(),
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp,
          ),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.main_brand_subtitle),
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
          ),
          color = BrandAmber,
        )
      }
    }

    HorizontalDivider(
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      thickness = 1.dp,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun MainScreenBrandHeaderPreview() {
  CarburetorTheme {
    MainScreenBrandHeader(modifier = Modifier.padding(16.dp))
  }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
  CarburetorTheme {
    MainScreenContent(
      uiState = MainScreenUiState.Success(mealCount = 5),
      onItemClick = {},
      onClearDatabase = {},
      onDismissClearMessage = {},
    )
  }
}

@Preview(showBackground = true, widthDp = 340)
@Composable
fun MainScreenPortraitPreview() {
  CarburetorTheme {
    MainScreenContent(
      uiState = MainScreenUiState.Success(mealCount = 0),
      onItemClick = {},
      onClearDatabase = {},
      onDismissClearMessage = {},
    )
  }
}

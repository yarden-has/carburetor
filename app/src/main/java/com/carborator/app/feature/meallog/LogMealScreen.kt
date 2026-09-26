package com.carborator.app.feature.meallog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carborator.app.R
import com.carborator.app.core.common.DefaultDispatcherProvider
import com.carborator.app.core.data.DefaultMealRepository
import com.carborator.app.core.model.MealLocation
import com.carborator.app.theme.CarboratorTheme
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun LogMealRoute(
  onBack: () -> Unit,
  onMealSaved: () -> Unit,
  viewModel: LogMealViewModel = viewModel {
    LogMealViewModel(DefaultMealRepository(), DefaultDispatcherProvider())
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  LogMealScreen(
    uiState = uiState,
    onAction = viewModel::handleAction,
    onBack = onBack,
    onMealSaved = onMealSaved,
    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogMealScreen(
  uiState: LogMealUiState,
  onAction: (LogMealAction) -> Unit,
  onBack: () -> Unit,
  onMealSaved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
  val formattedTime = timeFormatter.format(uiState.timestamp)

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.log_meal_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.log_meal_back_cd),
            )
          }
        },
        actions = {
          SuggestionChip(
            onClick = { /* Future: Date/Time picker dialog */ },
            label = {
              Text(
                text = "${stringResource(R.string.log_meal_now)}, $formattedTime",
                style = MaterialTheme.typography.labelMedium,
              )
            },
            modifier = Modifier.padding(end = 12.dp),
          )
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      )
    },
    bottomBar = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
      ) {
        Button(
          onClick = { onAction(LogMealAction.SaveMeal(onSuccess = onMealSaved)) },
          enabled = uiState.canSubmit,
          modifier = Modifier.fillMaxWidth().height(52.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            text = stringResource(R.string.log_meal_action_save),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp)
        .verticalScroll(scrollState),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. LOCATION SECTION
      Text(
        text = stringResource(R.string.log_meal_location_label),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (uiState.selectedLocation != null) {
        OutlinedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = uiState.selectedLocation.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${uiState.selectedLocation.visitCount} visits",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(onClick = { onAction(LogMealAction.ClearLocation) }) {
              Text(text = stringResource(R.string.log_meal_location_change))
            }
          }
        }
      } else {
        Box(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = uiState.locationQuery,
            onValueChange = { onAction(LogMealAction.UpdateLocationQuery(it)) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.log_meal_location_hint)) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            textStyle = TextStyle(textDirection = TextDirection.Content),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          )

          DropdownMenu(
            expanded = uiState.isLocationDropdownExpanded && uiState.locationSuggestions.isNotEmpty(),
            onDismissRequest = { onAction(LogMealAction.SetLocationDropdownExpanded(false)) },
            modifier = Modifier.fillMaxWidth(0.9f),
          ) {
            uiState.locationSuggestions.forEach { location ->
              DropdownMenuItem(
                text = {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(text = location.name, fontWeight = FontWeight.Medium)
                    Text(
                      text = "${location.visitCount} visits",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                },
                onClick = { onAction(LogMealAction.SelectLocation(location)) },
              )
            }
          }
        }

        // Quick Suggestions if any exist
        if (uiState.locationSuggestions.isNotEmpty()) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            uiState.locationSuggestions.take(3).forEach { location ->
              AssistChip(
                onClick = { onAction(LogMealAction.SelectLocation(location)) },
                label = { Text(location.name) },
              )
            }
          }
        }
      }

      // 2. MEAL NAME SECTION
      Text(
        text = stringResource(R.string.log_meal_name_label),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = uiState.mealName,
          onValueChange = { onAction(LogMealAction.UpdateMealName(it)) },
          modifier = Modifier.fillMaxWidth(),
          placeholder = { Text(stringResource(R.string.log_meal_name_hint)) },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          trailingIcon = {
            if (uiState.pastMealSuggestions.isNotEmpty()) {
              IconButton(onClick = {
                onAction(LogMealAction.SetMealNameDropdownExpanded(!uiState.isMealNameDropdownExpanded))
              }) {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
              }
            }
          },
          textStyle = TextStyle(textDirection = TextDirection.Content),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        DropdownMenu(
          expanded = uiState.isMealNameDropdownExpanded,
          onDismissRequest = { onAction(LogMealAction.SetMealNameDropdownExpanded(false)) },
          modifier = Modifier.fillMaxWidth(0.9f),
        ) {
          Text(
            text = stringResource(R.string.log_meal_past_meals_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
          uiState.pastMealSuggestions.forEach { pastMeal ->
            DropdownMenuItem(
              text = { Text(text = pastMeal, fontWeight = FontWeight.Medium) },
              onClick = { onAction(LogMealAction.SelectPastMeal(pastMeal)) },
            )
          }
        }
      }

      // 3. CARB HERO CARD (DIRECT NUMERIC ENTRY)
      OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        ),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.log_meal_carbs_label),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              AssistChip(
                onClick = { onAction(LogMealAction.AdjustCarbsBy(-5)) },
                label = { Text("-5g") },
              )
              AssistChip(
                onClick = { onAction(LogMealAction.AdjustCarbsBy(5)) },
                label = { Text("+5g") },
              )
              AssistChip(
                onClick = { onAction(LogMealAction.AdjustCarbsBy(10)) },
                label = { Text("+10g") },
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = uiState.carbsInput,
              onValueChange = { onAction(LogMealAction.UpdateCarbs(it)) },
              modifier = Modifier.width(140.dp),
              placeholder = {
                Text(
                  text = stringResource(R.string.log_meal_carbs_hint),
                  style = MaterialTheme.typography.headlineLarge,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth(),
                )
              },
              singleLine = true,
              textStyle = MaterialTheme.typography.headlineLarge.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
              ),
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
              ),
              shape = MaterialTheme.shapes.medium,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = stringResource(R.string.log_meal_unit_grams),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // 4. NOTES / DESCRIPTION SECTION
      Text(
        text = stringResource(R.string.log_meal_notes_label),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = uiState.notes,
        onValueChange = { onAction(LogMealAction.UpdateNotes(it)) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.log_meal_notes_hint)) },
        minLines = 3,
        maxLines = 5,
        shape = MaterialTheme.shapes.medium,
        textStyle = TextStyle(textDirection = TextDirection.Content),
      )

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
fun LogMealScreenPreview() {
  CarboratorTheme {
    LogMealScreen(
      uiState = LogMealUiState(
        locationQuery = "Chipotle",
        mealName = "Burrito Bowl",
        carbsInput = "48",
        notes = "Brown rice, chicken, black beans",
      ),
      onAction = {},
      onBack = {},
      onMealSaved = {},
    )
  }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
fun LogMealScreenDarkPreview() {
  CarboratorTheme(darkTheme = true) {
    LogMealScreen(
      uiState = LogMealUiState(
        locationQuery = "Chipotle",
        mealName = "Burrito Bowl",
        carbsInput = "48",
      ),
      onAction = {},
      onBack = {},
      onMealSaved = {},
    )
  }
}

@Preview(name = "RTL Mode (Hebrew)", showBackground = true, locale = "iw")
@Composable
fun LogMealScreenRtlPreview() {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    CarboratorTheme {
      LogMealScreen(
        uiState = LogMealUiState(
          locationQuery = "בית",
          mealName = "אורז ועוף",
          carbsInput = "42",
          notes = "אורז בסמטי, חזה עוף",
        ),
        onAction = {},
        onBack = {},
        onMealSaved = {},
      )
    }
  }
}

package com.carburetor.app.feature.meallog

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState

import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.carburetor.app.core.storage.MealPhotoStorage
import android.net.Uri
import java.io.File
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import android.text.format.DateFormat
import com.carburetor.app.R
import com.carburetor.app.core.common.DefaultDispatcherProvider
import com.carburetor.app.core.data.DefaultMealRepository
import com.carburetor.app.core.model.MealLocation
import com.carburetor.app.theme.BrandAmber
import com.carburetor.app.theme.BrandCharcoalDark
import com.carburetor.app.theme.CarburetorTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun LogMealRoute(
  onBack: () -> Unit,
  onMealSaved: () -> Unit,
  viewModel: LogMealViewModel = viewModel(
    factory = LogMealViewModel.provideFactory(
      (LocalContext.current.applicationContext as com.carburetor.app.CarburetorApplication).container.mealRepository
    )
  ),
) {
  val context = LocalContext.current
  DisposableEffect(Unit) {
    onDispose {
      val unpersisted = viewModel.uiState.value.photoUri
      if (unpersisted != null) {
        MealPhotoStorage(context).deletePhoto(unpersisted)
      }
      viewModel.handleAction(LogMealAction.Reset)
    }
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  LogMealScreen(
    uiState = uiState,
    onAction = viewModel::handleAction,
    onBack = {
      val unpersisted = viewModel.uiState.value.photoUri
      if (unpersisted != null) {
        MealPhotoStorage(context).deletePhoto(unpersisted)
      }
      viewModel.handleAction(LogMealAction.Reset)
      onBack()
    },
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
  val zoneId = ZoneId.systemDefault()
  val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(zoneId)
  val formattedTime = timeFormatter.format(uiState.timestamp)

  val context = LocalContext.current
  val photoStorage = remember { MealPhotoStorage(context) }
  var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
  var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    if (success && pendingPhotoUri != null) {
      val previousUri = uiState.photoUri
      if (previousUri != null && previousUri != pendingPhotoUri.toString()) {
        photoStorage.deletePhoto(previousUri)
      }
      onAction(LogMealAction.SetPhotoUri(pendingPhotoUri.toString()))
    } else {
      pendingPhotoFile?.let { file ->
        if (file.exists() && file.length() == 0L) {
          file.delete()
        }
      }
    }
    pendingPhotoFile = null
    pendingPhotoUri = null
  }

  val launchCamera: () -> Unit = {
    try {
      val (uri, file) = photoStorage.createPhotoUri()
      pendingPhotoUri = uri
      pendingPhotoFile = file
      cameraLauncher.launch(uri)
    } catch (_: Exception) {
      pendingPhotoFile?.delete()
      pendingPhotoFile = null
      pendingPhotoUri = null
    }
  }

  val todayLocalDate = LocalDate.now(zoneId)
  val mealLocalDate = uiState.timestamp.atZone(zoneId).toLocalDate()
  val timestampLabel = when {
    mealLocalDate == todayLocalDate && Duration.between(uiState.timestamp, Instant.now()).abs().toMinutes() < 2 -> {
      "${stringResource(R.string.log_meal_now)}, $formattedTime"
    }
    mealLocalDate == todayLocalDate -> {
      "${stringResource(R.string.log_meal_today)}, $formattedTime"
    }
    else -> {
      val dateFormatter = DateTimeFormatter.ofPattern("MMM d").withZone(zoneId)
      "${dateFormatter.format(uiState.timestamp)}, $formattedTime"
    }
  }

  if (uiState.isDatePickerVisible) {
    LogMealDateTimePicker(
      initialTimestamp = uiState.timestamp,
      onConfirm = { newInstant ->
        onAction(LogMealAction.UpdateTimestamp(newInstant))
      },
      onDismiss = {
        onAction(LogMealAction.SetDatePickerVisible(false))
      },
    )
  }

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
            onClick = { onAction(LogMealAction.SetDatePickerVisible(true)) },
            label = {
              Text(
                text = timestampLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = BrandAmber,
              )
            },
            shape = RoundedCornerShape(8.dp),
            border = SuggestionChipDefaults.suggestionChipBorder(
              borderColor = BrandAmber.copy(alpha = 0.5f),
              enabled = true,
            ),
            colors = SuggestionChipDefaults.suggestionChipColors(
              containerColor = BrandAmber.copy(alpha = 0.08f),
              labelColor = BrandAmber,
            ),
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
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = BrandAmber,
            contentColor = BrandCharcoalDark,
            disabledContainerColor = BrandAmber.copy(alpha = 0.35f),
            disabledContentColor = BrandCharcoalDark.copy(alpha = 0.38f),
          ),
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
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Place,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = BrandAmber,
        )
        Text(
          text = stringResource(R.string.log_meal_location_label),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (uiState.selectedLocation != null) {
        OutlinedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          ),
          border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            ) {
              Text(
                text = uiState.selectedLocation.name,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
              )
              Text(
                text = "${uiState.selectedLocation.visitCount} visits",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(
              onClick = { onAction(LogMealAction.ClearLocation) },
              colors = ButtonDefaults.textButtonColors(contentColor = BrandAmber),
            ) {
              Text(
                text = stringResource(R.string.log_meal_location_change),
                fontWeight = FontWeight.Bold,
              )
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
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Place,
                contentDescription = null,
                tint = BrandAmber,
                modifier = Modifier.size(20.dp),
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = BrandAmber,
              cursorColor = BrandAmber,
              focusedLeadingIconColor = BrandAmber,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
          )

          DropdownMenu(
            expanded = !uiState.isSaving && uiState.isLocationDropdownExpanded && uiState.locationSuggestions.isNotEmpty(),
            onDismissRequest = { onAction(LogMealAction.SetLocationDropdownExpanded(false)) },
            properties = PopupProperties(focusable = false),
            modifier = Modifier.fillMaxWidth(0.9f),
          ) {
            uiState.locationSuggestions.forEach { location ->
              DropdownMenuItem(
                text = {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = location.name,
                      style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                      fontWeight = FontWeight.Medium,
                    )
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
                label = {
                  Text(
                    text = location.name,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                  )
                },
                shape = RoundedCornerShape(8.dp),
                border = AssistChipDefaults.assistChipBorder(
                  borderColor = BrandAmber.copy(alpha = 0.35f),
                  enabled = true,
                ),
                colors = AssistChipDefaults.assistChipColors(
                  containerColor = BrandAmber.copy(alpha = 0.08f),
                  labelColor = MaterialTheme.colorScheme.onSurface,
                ),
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
        color = MaterialTheme.colorScheme.onSurface,
      )

      Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = uiState.mealName,
          onValueChange = { onAction(LogMealAction.UpdateMealName(it)) },
          modifier = Modifier.fillMaxWidth(),
          placeholder = { Text(stringResource(R.string.log_meal_name_hint)) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          trailingIcon = {
            if (uiState.pastMealSuggestions.isNotEmpty()) {
              IconButton(onClick = {
                onAction(LogMealAction.SetMealNameDropdownExpanded(!uiState.isMealNameDropdownExpanded))
              }) {
                Icon(
                  Icons.Default.ArrowDropDown,
                  contentDescription = null,
                  tint = BrandAmber,
                )
              }
            }
          },
          textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BrandAmber,
            cursorColor = BrandAmber,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
        )

        DropdownMenu(
          expanded = !uiState.isSaving && uiState.isMealNameDropdownExpanded && uiState.pastMealSuggestions.isNotEmpty(),
          onDismissRequest = { onAction(LogMealAction.SetMealNameDropdownExpanded(false)) },
          properties = PopupProperties(focusable = false),
          modifier = Modifier.fillMaxWidth(0.9f),
        ) {
          Text(
            text = stringResource(R.string.log_meal_past_meals_title),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = BrandAmber,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
          uiState.pastMealSuggestions.forEach { pastMeal ->
            DropdownMenuItem(
              text = {
                Text(
                  text = pastMeal,
                  style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.fillMaxWidth(),
                )
              },
              onClick = { onAction(LogMealAction.SelectPastMeal(pastMeal)) },
            )
          }
        }
      }

      // 3. CARB HERO CARD (DIRECT NUMERIC ENTRY)
      OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        ),
        border = BorderStroke(1.5.dp, BrandAmber.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.log_meal_carbs_label),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = BrandAmber,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              AssistChip(
                onClick = { onAction(LogMealAction.AdjustCarbsBy(-5)) },
                label = { Text("-5g", fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(8.dp),
                border = AssistChipDefaults.assistChipBorder(
                  borderColor = MaterialTheme.colorScheme.outlineVariant,
                  enabled = true,
                ),
                colors = AssistChipDefaults.assistChipColors(
                  containerColor = MaterialTheme.colorScheme.surface,
                  labelColor = MaterialTheme.colorScheme.onSurface,
                ),
              )
              AssistChip(
                onClick = { onAction(LogMealAction.AdjustCarbsBy(5)) },
                label = { Text("+5g", fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(8.dp),
                border = AssistChipDefaults.assistChipBorder(
                  borderColor = BrandAmber.copy(alpha = 0.4f),
                  enabled = true,
                ),
                colors = AssistChipDefaults.assistChipColors(
                  containerColor = BrandAmber.copy(alpha = 0.1f),
                  labelColor = BrandAmber,
                ),
              )
              AssistChip(
                onClick = { onAction(LogMealAction.AdjustCarbsBy(10)) },
                label = { Text("+10g", fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(8.dp),
                border = AssistChipDefaults.assistChipBorder(
                  borderColor = BrandAmber.copy(alpha = 0.4f),
                  enabled = true,
                ),
                colors = AssistChipDefaults.assistChipColors(
                  containerColor = BrandAmber.copy(alpha = 0.1f),
                  labelColor = BrandAmber,
                ),
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = uiState.carbsInput,
              onValueChange = { onAction(LogMealAction.UpdateCarbs(it)) },
              modifier = Modifier.width(130.dp),
              placeholder = {
                Text(
                  text = stringResource(R.string.log_meal_carbs_hint),
                  style = MaterialTheme.typography.displaySmall,
                  textAlign = TextAlign.Center,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.fillMaxWidth(),
                  color = MaterialTheme.colorScheme.outline,
                )
              },
              singleLine = true,
              textStyle = MaterialTheme.typography.displaySmall.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.ExtraBold,
                color = BrandAmber,
              ),
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
              ),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandAmber,
                cursorColor = BrandAmber,
                unfocusedBorderColor = BrandAmber.copy(alpha = 0.5f),
              ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = stringResource(R.string.log_meal_unit_grams),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // EXTENDED BOLUS SECTION
      ExtendedBolusCard(
        uiState = uiState,
        onAction = onAction,
      )

      // 4. MEAL PHOTO SECTION (OPTIONAL)
      LogMealPhotoSection(
        photoUri = uiState.photoUri,
        onTakePhoto = launchCamera,
        onRemovePhoto = {
          uiState.photoUri?.let { uri -> photoStorage.deletePhoto(uri) }
          onAction(LogMealAction.RemovePhoto)
        },
      )

      // 5. NOTES / DESCRIPTION SECTION
      Text(
        text = stringResource(R.string.log_meal_notes_label),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = uiState.notes,
        onValueChange = { onAction(LogMealAction.UpdateNotes(it)) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.log_meal_notes_hint)) },
        minLines = 3,
        maxLines = 5,
        shape = RoundedCornerShape(12.dp),
        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = BrandAmber,
          cursorColor = BrandAmber,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
      )

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogMealDateTimePicker(
  initialTimestamp: Instant,
  onConfirm: (Instant) -> Unit,
  onDismiss: () -> Unit,
) {
  val zoneId = ZoneId.systemDefault()
  val initialZoned = remember(initialTimestamp) { initialTimestamp.atZone(zoneId) }
  var selectedLocalDate by remember { mutableStateOf(initialZoned.toLocalDate()) }
  var isDatePickerOpen by remember { mutableStateOf(false) }

  val timePickerState = rememberTimePickerState(
    initialHour = initialZoned.hour,
    initialMinute = initialZoned.minute,
    is24Hour = DateFormat.is24HourFormat(LocalContext.current),
  )

  if (isDatePickerOpen) {
    val initialDateMillis = selectedLocalDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = initialDateMillis,
    )
    DatePickerDialog(
      onDismissRequest = { isDatePickerOpen = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              selectedLocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
            }
            isDatePickerOpen = false
          },
          colors = ButtonDefaults.textButtonColors(contentColor = BrandAmber),
        ) {
          Text(
            text = stringResource(R.string.log_meal_dialog_confirm),
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { isDatePickerOpen = false }) {
          Text(stringResource(R.string.log_meal_dialog_cancel))
        }
      },
    ) {
      DatePicker(
        state = datePickerState,
        title = {
          Text(
            text = stringResource(R.string.log_meal_date_dialog_title),
            modifier = Modifier.padding(start = 24.dp, top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
          )
        },
      )
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.log_meal_time_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        val today = LocalDate.now(zoneId)
        val dateDisplay = if (selectedLocalDate == today) {
          "${stringResource(R.string.log_meal_today)}, ${DateTimeFormatter.ofPattern("MMM d").format(selectedLocalDate)}"
        } else {
          DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy").format(selectedLocalDate)
        }

        OutlinedCard(
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
          border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.4f)),
          colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = dateDisplay,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
            TextButton(
              onClick = { isDatePickerOpen = true },
              colors = ButtonDefaults.textButtonColors(contentColor = BrandAmber),
            ) {
              Text(
                text = stringResource(R.string.log_meal_change_date),
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        TimePicker(
          state = timePickerState,
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val updatedLocalTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
          val updatedZonedDateTime = selectedLocalDate.atTime(updatedLocalTime).atZone(zoneId)
          onConfirm(updatedZonedDateTime.toInstant())
        },
        colors = ButtonDefaults.textButtonColors(contentColor = BrandAmber),
      ) {
        Text(
          text = stringResource(R.string.log_meal_dialog_confirm),
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.log_meal_dialog_cancel))
      }
    },
  )
}

@Composable
private fun ExtendedBolusCard(
  uiState: LogMealUiState,
  onAction: (LogMealAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor = if (uiState.isExtendedBolusEnabled) {
    BrandAmber.copy(alpha = 0.5f)
  } else {
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  }
  val containerColor = if (uiState.isExtendedBolusEnabled) {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
  } else {
    MaterialTheme.colorScheme.surface
  }
  OutlinedCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.outlinedCardColors(containerColor = containerColor),
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = stringResource(R.string.log_meal_extended_bolus_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.log_meal_extended_bolus_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = uiState.isExtendedBolusEnabled,
          onCheckedChange = { onAction(LogMealAction.ToggleExtendedBolus) },
          colors = SwitchDefaults.colors(
            checkedThumbColor = BrandCharcoalDark,
            checkedTrackColor = BrandAmber,
            checkedBorderColor = BrandAmber,
          ),
        )
      }

      if (uiState.isExtendedBolusEnabled) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // 1. NOW (IMMEDIATE)
        PercentageStepperRow(
          label = stringResource(R.string.log_meal_extended_bolus_now_label),
          value = uiState.nowPercentageInput,
          onValueChange = { onAction(LogMealAction.UpdateNowPercentage(it)) },
          onAdjust = { delta -> onAction(LogMealAction.AdjustNowPercentage(delta)) },
          isDecreaseEnabled = (uiState.parsedNowPercentage ?: 0) > 0,
          isIncreaseEnabled = (uiState.parsedNowPercentage ?: 0) < 100,
        )

        // 2. EXTENDED
        PercentageStepperRow(
          label = stringResource(R.string.log_meal_extended_bolus_extended_label),
          value = uiState.extendedPercentageInput,
          onValueChange = { onAction(LogMealAction.UpdateExtendedPercentage(it)) },
          onAdjust = { delta -> onAction(LogMealAction.AdjustExtendedPercentage(delta)) },
          isDecreaseEnabled = (uiState.parsedExtendedPercentage ?: 0) > 0,
          isIncreaseEnabled = (uiState.parsedExtendedPercentage ?: 0) < 100,
        )

        // 3. DURATION
        DurationStepperRow(
          durationMinutes = uiState.durationMinutes,
          onAdjust = { delta -> onAction(LogMealAction.AdjustDuration(delta)) },
        )
      }
    }
  }
}

@Composable
private fun PercentageStepperRow(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  onAdjust: (Int) -> Unit,
  isDecreaseEnabled: Boolean,
  isIncreaseEnabled: Boolean,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AssistChip(
        onClick = { onAdjust(-5) },
        enabled = isDecreaseEnabled,
        label = { Text(stringResource(R.string.log_meal_extended_bolus_step_down_5)) },
        shape = RoundedCornerShape(8.dp),
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          modifier = Modifier.width(76.dp),
          singleLine = true,
          textStyle = MaterialTheme.typography.titleMedium.copy(
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
          ),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next,
          ),
          shape = RoundedCornerShape(8.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BrandAmber,
            cursorColor = BrandAmber,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.log_meal_extended_bolus_unit_percent),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      AssistChip(
        onClick = { onAdjust(5) },
        enabled = isIncreaseEnabled,
        label = { Text(stringResource(R.string.log_meal_extended_bolus_step_up_5)) },
        shape = RoundedCornerShape(8.dp),
        colors = AssistChipDefaults.assistChipColors(
          containerColor = BrandAmber.copy(alpha = 0.08f),
          labelColor = BrandAmber,
        ),
        border = AssistChipDefaults.assistChipBorder(
          borderColor = BrandAmber.copy(alpha = 0.35f),
          enabled = isIncreaseEnabled,
        ),
      )
    }
  }
}

@Composable
private fun DurationStepperRow(
  durationMinutes: Int,
  onAdjust: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hours = durationMinutes / 60
  val minutes = durationMinutes % 60
  val durationText = stringResource(R.string.log_meal_extended_bolus_duration_format, hours, minutes)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = stringResource(R.string.log_meal_extended_bolus_duration_label),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AssistChip(
        onClick = { onAdjust(-30) },
        enabled = durationMinutes > 30,
        label = { Text(stringResource(R.string.log_meal_extended_bolus_step_down_30m)) },
        shape = RoundedCornerShape(8.dp),
      )

      Text(
        text = durationText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      AssistChip(
        onClick = { onAdjust(30) },
        enabled = durationMinutes < 360,
        label = { Text(stringResource(R.string.log_meal_extended_bolus_step_up_30m)) },
        shape = RoundedCornerShape(8.dp),
        colors = AssistChipDefaults.assistChipColors(
          containerColor = BrandAmber.copy(alpha = 0.08f),
          labelColor = BrandAmber,
        ),
        border = AssistChipDefaults.assistChipBorder(
          borderColor = BrandAmber.copy(alpha = 0.35f),
          enabled = durationMinutes < 360,
        ),
      )
    }
  }
}

@Composable
private fun LogMealPhotoSection(
  photoUri: String?,
  onTakePhoto: () -> Unit,
  onRemovePhoto: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(R.string.log_meal_photo_label),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (photoUri == null) {
      OutlinedCard(
        onClick = onTakePhoto,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.log_meal_photo_add),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    } else {
      OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          AsyncImage(
            model = photoUri,
            contentDescription = stringResource(R.string.log_meal_photo_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(180.dp)
              .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onTakePhoto,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.padding(end = 8.dp),
            ) {
              Text(stringResource(R.string.log_meal_photo_retake))
            }
            TextButton(
              onClick = onRemovePhoto,
              colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
              Text(stringResource(R.string.log_meal_photo_remove))
            }
          }
        }
      }
    }
  }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
fun LogMealScreenPreview() {

  CarburetorTheme {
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
  CarburetorTheme(darkTheme = true) {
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
    CarburetorTheme {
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

@Preview(name = "Extended Bolus Active", showBackground = true)
@Composable
fun LogMealScreenExtendedBolusPreview() {
  CarburetorTheme {
    LogMealScreen(
      uiState = LogMealUiState(
        locationQuery = "Chipotle",
        mealName = "Burrito Bowl",
        carbsInput = "55",
        isExtendedBolusEnabled = true,
        nowPercentageInput = "60",
        extendedPercentageInput = "40",
        durationMinutes = 120,
      ),
      onAction = {},
      onBack = {},
      onMealSaved = {},
    )
  }
}


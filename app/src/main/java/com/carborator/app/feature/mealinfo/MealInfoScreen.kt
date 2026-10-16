package com.carburetor.app.feature.mealinfo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carburetor.app.core.storage.MealPhotoStorage
import android.net.Uri
import java.io.File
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
fun MealInfoRoute(
  mealId: String,
  onBack: () -> Unit,
  onNavigateHome: () -> Unit,
  onNavigateToMeal: (String) -> Unit,
  modifier: Modifier = Modifier,
  onMealDeleted: () -> Unit = onBack,
  viewModel: MealInfoViewModel = viewModel(
    key = "MealInfo_$mealId",
    factory = MealInfoViewModel.provideFactory(
      mealId = mealId,
      repository = (LocalContext.current.applicationContext as CarburetorApplication).container.mealRepository
    )
  ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  MealInfoScreen(
    uiState = uiState,
    onAction = viewModel::handleAction,
    onBack = onBack,
    onNavigateHome = onNavigateHome,
    onNavigateToMeal = onNavigateToMeal,
    onMealDeleted = onMealDeleted,
    modifier = modifier.fillMaxSize().safeDrawingPadding(),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealInfoScreen(
  uiState: MealInfoUiState,
  onAction: (MealInfoAction) -> Unit,
  onBack: () -> Unit,
  onNavigateHome: () -> Unit,
  onNavigateToMeal: (String) -> Unit,
  modifier: Modifier = Modifier,
  onMealDeleted: () -> Unit = onBack,
) {
  val context = LocalContext.current
  val photoStorage = remember { MealPhotoStorage(context) }
  var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
  var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    if (success && pendingPhotoUri != null) {
      onAction(MealInfoAction.UpdatePhoto(pendingPhotoUri.toString()))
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

  var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.meal_info_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.meal_info_back_cd),
            )
          }
        },
        actions = {
          if (uiState is MealInfoUiState.Success) {
            IconButton(onClick = { showDeleteDialog = true }) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.meal_info_delete_cd),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
          IconButton(onClick = onNavigateHome) {
            Icon(
              imageVector = Icons.Default.Home,
              contentDescription = stringResource(R.string.meal_info_home_cd),
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      )
    },
  ) { paddingValues ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues),
    ) {
      when (uiState) {
        MealInfoUiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandAmber)
          }
        }

        MealInfoUiState.NotFound -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(R.string.meal_info_not_found),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }

        is MealInfoUiState.Success -> {
          MealInfoContent(
            state = uiState,
            onAction = onAction,
            onLaunchCamera = launchCamera,
            onNavigateToMeal = onNavigateToMeal,
          )
        }
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = {
        Text(
          text = stringResource(R.string.meal_info_delete_dialog_title),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.meal_info_delete_dialog_message),
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            onAction(MealInfoAction.DeleteMeal(onSuccess = onMealDeleted))
          },
          colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
          ),
        ) {
          Text(
            text = stringResource(R.string.meal_info_delete_confirm),
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteDialog = false }
        ) {
          Text(text = stringResource(R.string.meal_info_delete_cancel))
        }
      },
    )
  }
}

@Composable
private fun MealInfoContent(
  state: MealInfoUiState.Success,
  onAction: (MealInfoAction) -> Unit,
  onLaunchCamera: () -> Unit,
  onNavigateToMeal: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. MEAL HERO HEADER
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = state.meal.name,
        style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Place,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = BrandAmber,
          )
          Text(
            text = state.meal.locationName,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text = "•",
          color = MaterialTheme.colorScheme.outlineVariant,
        )

        Text(
          text = state.formattedTimestamp,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (state.isActive) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = BrandAmber.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.7f)),
          modifier = Modifier.padding(top = 4.dp),
        ) {
          Text(
            text = stringResource(R.string.meal_info_active_pill, state.formattedRelativeTime),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = BrandAmber,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    // 2. TOTAL CARBOHYDRATES HERO CARD
    OutlinedCard(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.outlinedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.meal_info_carbs_label),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${state.meal.carbsGrams}",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(R.string.log_meal_unit_grams),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp),
          )
        }
      }
    }

    // EXTENDED BOLUS CARD (IF PRESENT)
    if (state.meal.extendedBolus != null) {
      val bolus = state.meal.extendedBolus
      val hours = bolus.durationMinutes / 60
      val minutes = bolus.durationMinutes % 60
      val durationFormatted = stringResource(R.string.log_meal_extended_bolus_duration_format, hours, minutes)

      OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = stringResource(R.string.meal_info_extended_bolus_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.meal_info_extended_bolus_now, bolus.nowPercentage),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.meal_info_extended_bolus_extended, bolus.extendedPercentage),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.meal_info_extended_bolus_duration, durationFormatted),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // 3. MEAL PHOTO SECTION (OPTIONAL / ACTIVE EDITABLE)
    MealInfoPhotoSection(
      photoUri = state.meal.photoUri,
      isActive = state.isActive,
      onTakePhoto = onLaunchCamera,
      onRemovePhoto = { onAction(MealInfoAction.RemovePhoto) },
    )

    // 4. INLINE NOTES / DESCRIPTION SECTION
    OutlinedCard(

      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.outlinedCardColors(
        containerColor = MaterialTheme.colorScheme.surface,
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.meal_info_notes_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          if (state.isActive && state.isNotesDirty) {
            Button(
              onClick = { onAction(MealInfoAction.SaveNotes) },
              enabled = !state.isSavingNotes,
              colors = ButtonDefaults.buttonColors(
                containerColor = BrandAmber,
                contentColor = BrandCharcoalDark,
              ),
              shape = RoundedCornerShape(8.dp),
            ) {
              if (state.isSavingNotes) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  color = BrandCharcoalDark,
                  strokeWidth = 2.dp,
                )
              } else {
                Text(
                  text = stringResource(R.string.meal_info_save_note),
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        if (state.isActive) {
          OutlinedTextField(
            value = state.notesInput,
            onValueChange = { onAction(MealInfoAction.UpdateNotes(it)) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.meal_info_notes_hint)) },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(12.dp),
            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = BrandAmber,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
          )

          if (state.isNotesDirty) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              OutlinedButton(
                onClick = { onAction(MealInfoAction.DiscardNotes) },
                shape = RoundedCornerShape(8.dp),
              ) {
                Text("Discard")
              }
            }
          }
        } else {
          // Read-only historical notes
          Text(
            text = state.meal.notes.ifBlank { "No notes recorded for this meal." },
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
            color = if (state.meal.notes.isNotBlank()) {
              MaterialTheme.colorScheme.onSurface
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.fillMaxWidth(),
          )

          Text(
            text = stringResource(R.string.meal_info_notes_finalized),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
          )
        }
      }
    }

    // 4. RELATED ENTRIES SECTION ("Other Entries for This Meal")
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.meal_info_related_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (state.relatedPastEntries.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.meal_info_related_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          state.relatedPastEntries.forEach { otherMeal ->
            RelatedMealCard(
              meal = otherMeal,
              onClick = { onNavigateToMeal(otherMeal.id) },
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun RelatedMealCard(
  meal: LoggedMeal,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedCard(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.outlinedCardColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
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
            text = meal.locationName,
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (meal.notes.isNotBlank()) {
          Text(
            text = meal.notes,
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        ) {
          Text(
            text = stringResource(R.string.history_carbs_display, meal.carbsGrams),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = MaterialTheme.colorScheme.outline,
        )
      }
    }
  }
}

@Composable
private fun MealInfoPhotoSection(
  photoUri: String?,
  isActive: Boolean,
  onTakePhoto: () -> Unit,
  onRemovePhoto: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (photoUri == null && !isActive) return

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(R.string.meal_info_photo_title),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )

    if (photoUri == null) {
      OutlinedCard(
        onClick = onTakePhoto,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
            tint = BrandAmber,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.meal_info_photo_add),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = BrandAmber,
          )
        }
      }
    } else {
      OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          AsyncImage(
            model = photoUri,
            contentDescription = stringResource(R.string.log_meal_photo_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(200.dp)
              .clip(
                if (isActive) RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                else RoundedCornerShape(16.dp)
              ),
          )

          if (isActive) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.End,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = onTakePhoto,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(end = 8.dp),
              ) {
                Text(stringResource(R.string.meal_info_photo_retake))
              }
              TextButton(
                onClick = onRemovePhoto,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
              ) {
                Text(stringResource(R.string.meal_info_photo_remove))
              }
            }
          }
        }
      }
    }
  }
}

@Preview(name = "Meal Info - Active Meal (Light)", showBackground = true)
@Composable
fun MealInfoActivePreview() {
  CarburetorTheme {
    MealInfoScreen(
      uiState = MealInfoUiState.Success(
        meal = LoggedMeal(
          id = "1",
          locationName = "Sweetgreen",
          name = "Grilled Salmon & Quinoa",
          carbsGrams = 45,
          notes = "Brown rice base, light olive oil, avocado on the side",
          timestamp = Instant.now(),
          photoUri = "content://com.carburetor.app/meal_1.jpg",
        ),
        isActive = true,
        formattedTimestamp = "Today, 12:45 PM",
        formattedRelativeTime = "2h ago",
        notesInput = "Brown rice base, light olive oil, avocado on the side",
        isNotesDirty = false,
        isSavingNotes = false,
        relatedPastEntries = listOf(
          LoggedMeal(
            id = "2",
            locationName = "Sweetgreen",
            name = "Grilled Salmon & Quinoa",
            carbsGrams = 48,
            notes = "With sweet potatoes",
            timestamp = Instant.now(),
          ),
          LoggedMeal(
            id = "3",
            locationName = "Sweetgreen",
            name = "Grilled Salmon & Quinoa",
            carbsGrams = 45,
            notes = "",
            timestamp = Instant.now(),
          ),
        ),
      ),
      onAction = {},
      onBack = {},
      onNavigateHome = {},
      onNavigateToMeal = {},
    )
  }
}

@Preview(name = "Meal Info - Inactive Meal (Dark)", showBackground = true)
@Composable
fun MealInfoInactiveDarkPreview() {
  CarburetorTheme(darkTheme = true) {
    MealInfoScreen(
      uiState = MealInfoUiState.Success(
        meal = LoggedMeal(
          id = "1",
          locationName = "Chipotle",
          name = "Burrito Bowl",
          carbsGrams = 54,
          notes = "Brown rice, pinto beans, chicken, guacamole",
          timestamp = Instant.now(),
          extendedBolus = com.carburetor.app.core.model.ExtendedBolus(
            nowPercentage = 60,
            extendedPercentage = 40,
            durationMinutes = 120,
          ),
        ),
        isActive = false,

        formattedTimestamp = "Sep 15, 2026 • 19:30",
        formattedRelativeTime = "12d ago",
        notesInput = "Brown rice, pinto beans, chicken, guacamole",
        isNotesDirty = false,
        isSavingNotes = false,
        relatedPastEntries = emptyList(),
      ),
      onAction = {},
      onBack = {},
      onNavigateHome = {},
      onNavigateToMeal = {},
    )
  }
}

@Preview(name = "Meal Info - RTL (Hebrew)", showBackground = true, locale = "iw")
@Composable
fun MealInfoRtlPreview() {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    CarburetorTheme {
      MealInfoScreen(
        uiState = MealInfoUiState.Success(
          meal = LoggedMeal(
            id = "1",
            locationName = "בית",
            name = "חזה עוף עם אורז",
            carbsGrams = 42,
            notes = "חזה עוף צלוי, אורז בסמטי",
            timestamp = Instant.now(),
          ),
          isActive = true,
          formattedTimestamp = "היום, 12:45",
          formattedRelativeTime = "לפני שעתיים",
          notesInput = "חזה עוף צלוי, אורז בסמטי",
          isNotesDirty = true,
          isSavingNotes = false,
          relatedPastEntries = emptyList(),
        ),
        onAction = {},
        onBack = {},
        onNavigateHome = {},
        onNavigateToMeal = {},
      )
    }
  }
}

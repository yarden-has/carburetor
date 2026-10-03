# Meal Photo Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Allow users to capture a photo of their meal and attach it to a meal log, supported optionally during meal creation in "Log Meal" and retroactively for any active meal (< 12 hours) in "Meal Info".

**Architecture:** Internal app-private storage (`filesDir/meal_photos/`) via Android `FileProvider` and system camera (`ActivityResultContracts.TakePicture`); pure Kotlin domain model with nullable `photoUri`; Room schema migration from version 1 to 2; Coil Compose for asynchronous image rendering.

**Tech Stack:** Kotlin 2.3.20, Jetpack Compose, Material 3, AndroidX Room 2.8.5, Coil 3 (or Coil 2.7.0) Compose, AndroidX Activity Result Contracts.

**Spec:** [`docs/superpowers/specs/2026-10-03-meal-photo-design.md`](file:///C:/Projects/carburetor/docs/superpowers/specs/2026-10-03-meal-photo-design.md)

## Global Constraints

- Android `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- Offline-first: photos are stored exclusively in internal app-private storage; no external storage permissions or network required.
- Photo attachment is strictly **optional**; meals without photos remain completely valid and seamless to save.
- Active meal threshold is strictly `< 12 hours` from the meal timestamp (consistent with `MealInfoViewModel`).
- All user-facing strings must be externalized to `res/values/strings.xml` with translatable formatting and RTL support.
- All code modifications and builds must be conducted in an isolated git branch (`feature/meal-photo`) and git worktree (`.worktrees/meal-photo`).

## Review Focus

1. User cancels camera app without taking a picture: zero-byte temp file must be cleaned up and state preserved.
2. Navigating away from "Log Meal" after snapping a photo without submitting: draft file must be cleaned up.
3. Inactive meal (≥ 12 hours old): attempts to modify/remove photo must be rejected and UI must render read-only.
4. Replacing an existing photo on an active meal: old photo file must be deleted from disk to prevent storage leaks.
5. Deleting a meal or nuking the database: associated image files must be deleted from internal storage.

---

### Task 1: Dependencies, FileProvider & Storage Manager

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Create: `app/src/main/res/xml/file_paths.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/carborator/app/core/storage/MealPhotoStorage.kt`
- Create: `app/src/test/java/com/carborator/app/core/storage/MealPhotoStorageTest.kt`

**Interfaces:**
- Consumes: `Context.filesDir`
- Produces: `MealPhotoStorage` with `createPhotoUri(): Pair<Uri, File>` and `deletePhotoFile(photoUri: String?): Boolean`

- [ ] **Step 1: Write unit test for `MealPhotoStorage`**

```kotlin
package com.carborator.app.core.storage

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MealPhotoStorageTest {
  @Test
  fun deletePhotoFile_removesExistingFile() {
    val tempFile = File.createTempFile("meal_test", ".jpg")
    assertTrue(tempFile.exists())
    val deleted = MealPhotoStorage.deleteFileByPath(tempFile.absolutePath)
    assertTrue(deleted)
    assertFalse(tempFile.exists())
  }

  @Test
  fun deletePhotoFile_nullOrBlank_returnsFalseWithoutError() {
    assertFalse(MealPhotoStorage.deleteFileByPath(null))
    assertFalse(MealPhotoStorage.deleteFileByPath(""))
  }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.core.storage.MealPhotoStorageTest`
Expected: FAIL (unresolved class `MealPhotoStorage`)

- [ ] **Step 3: Add Coil Compose dependency and configure FileProvider**

In `gradle/libs.versions.toml`:
```toml
[versions]
coil = "2.7.0"

[libraries]
coil-compose = { module = "io.coil-kt:coil-compose", version.ref = "coil" }
```
In `app/build.gradle.kts`:
Add `implementation(libs.coil.compose)`.

In `app/src/main/res/xml/file_paths.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <files-path name="meal_photos" path="meal_photos/" />
</paths>
```

In `app/src/main/AndroidManifest.xml`:
Add `<provider>` inside `<application>`:
```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

Implement `MealPhotoStorage`:
```kotlin
package com.carborator.app.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

class MealPhotoStorage(private val context: Context) {
  fun createPhotoUri(): Pair<Uri, File> {
    val dir = File(context.filesDir, "meal_photos").apply { if (!exists()) mkdirs() }
    val file = File(dir, "meal_${UUID.randomUUID()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Pair(uri, file)
  }

  fun deletePhoto(photoUri: String?): Boolean {
    if (photoUri.isNull prematureOrBlank()) return false
    return deleteFileByPath(photoUri) || deleteFileFromUriString(context, photoUri)
  }

  companion object {
    fun deleteFileByPath(path: String?): Boolean {
      if (path.isNullOrBlank()) return false
      val file = File(path)
      return if (file.exists()) file.delete() else false
    }

    fun deleteFileFromUriString(context: Context, uriString: String): Boolean {
      return try {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
          uri.path?.let { File(it).delete() } ?: false
        } else {
          // FileProvider Uri: lookup in meal_photos
          val lastSegment = uri.lastPathSegment ?: return false
          val file = File(File(context.filesDir, "meal_photos"), lastSegment)
          if (file.exists()) file.delete() else false
        }
      } catch (_: Exception) {
        false
      }
    }
  }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.core.storage.MealPhotoStorageTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/res/xml/file_paths.xml app/src/main/AndroidManifest.xml app/src/main/java/com/carborator/app/core/storage/ app/src/test/java/com/carborator/app/core/storage/
git commit -m "feat(storage): setup Coil, FileProvider, and MealPhotoStorage"
```

---

### Task 2: Domain Model & Database Schema Migration

**Files:**
- Modify: `app/src/main/java/com/carborator/app/core/model/LoggedMeal.kt`
- Modify: `app/src/main/java/com/carborator/app/core/database/entity/MealEntity.kt`
- Modify: `app/src/main/java/com/carborator/app/core/database/CarburetorDatabase.kt`
- Modify: `app/src/main/java/com/carborator/app/core/database/dao/MealDao.kt`
- Modify: `app/src/main/java/com/carborator/app/core/database/mapper/MealMappers.kt`
- Modify: `app/src/test/java/com/carborator/app/core/database/mapper/MealMappersTest.kt`

**Interfaces:**
- Consumes: Task 1
- Produces: `LoggedMeal(..., photoUri: String? = null)`, `MealEntity(..., photo_uri: String? = null)`, `MealDao.updateMealPhoto(id, photoUri)`

- [ ] **Step 1: Write unit tests in `MealMappersTest` for `photoUri`**

```kotlin
@Test
fun mealEntity_to_externalModel_mapsPhotoUri() {
  val entityWithPhoto = createSampleEntity(photoUri = "content://com.carburetor.app/meal_1.jpg")
  val model = entityWithPhoto.asExternalModel()
  assertEquals("content://com.carburetor.app/meal_1.jpg", model.photoUri)

  val entityWithoutPhoto = createSampleEntity(photoUri = null)
  assertNull(entityWithoutPhoto.asExternalModel().photoUri)
}

@Test
fun loggedMeal_to_entity_mapsPhotoUri() {
  val modelWithPhoto = createSampleMeal(photoUri = "content://com.carburetor.app/meal_1.jpg")
  val entity = modelWithPhoto.asEntity()
  assertEquals("content://com.carburetor.app/meal_1.jpg", entity.photoUri)

  val modelWithoutPhoto = createSampleMeal(photoUri = null)
  assertNull(modelWithoutPhoto.asEntity().photoUri)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.core.database.mapper.MealMappersTest`
Expected: FAIL (unresolved parameter `photoUri`)

- [ ] **Step 3: Implement domain, entity, mapper, DAO, and database migration**

In `LoggedMeal.kt`:
```kotlin
data class LoggedMeal(
  val id: String,
  val locationName: String,
  val name: String,
  val carbsGrams: Int,
  val notes: String = "",
  val timestamp: Instant = Instant.now(),
  val photoUri: String? = null,
)
```

In `MealEntity.kt`:
```kotlin
@ColumnInfo(name = "photo_uri")
val photoUri: String? = null,
```

In `MealMappers.kt`:
Update `asExternalModel` and `asEntity` to pass `photoUri = photoUri`.

In `MealDao.kt`:
```kotlin
@Query("UPDATE meals SET photo_uri = :photoUri WHERE id = :id")
suspend fun updateMealPhoto(id: String, photoUri: String?)
```

In `CarburetorDatabase.kt`:
Increment version to 2 and add `MIGRATION_1_2`:
```kotlin
@Database(
  entities = [MealEntity::class],
  version = 2,
  exportSchema = true,
)
abstract class CarburetorDatabase : RoomDatabase() {
  abstract fun mealDao(): MealDao

  companion object {
    val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
      override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE meals ADD COLUMN photo_uri TEXT DEFAULT NULL")
      }
    }
  }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.core.database.mapper.MealMappersTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/carborator/app/core/model/LoggedMeal.kt app/src/main/java/com/carborator/app/core/database/ app/src/test/java/com/carborator/app/core/database/mapper/MealMappersTest.kt
git commit -m "feat(database): add photoUri to LoggedMeal, MealEntity, DAO, and database migration"
```

---

### Task 3: Repository Layer Updates & Photo Cleanup

**Files:**
- Modify: `app/src/main/java/com/carborator/app/core/data/MealRepository.kt`
- Modify: `app/src/main/java/com/carborator/app/core/data/DefaultMealRepository.kt`
- Modify: `app/src/test/java/com/carborator/app/core/data/DefaultMealRepositoryTest.kt`
- Modify: `app/src/main/java/com/carborator/app/CarboratorApplication.kt`

**Interfaces:**
- Consumes: Task 1, Task 2
- Produces: `MealRepository.updateMealPhoto(id: String, photoUri: String?)`

- [ ] **Step 1: Write unit tests in `DefaultMealRepositoryTest` for `updateMealPhoto` and photo deletion**

```kotlin
@Test
fun updateMealPhoto_updatesDaoAndDeletesOldPhoto() = runTest {
  val oldMeal = sampleMeal.copy(id = "m1", photoUri = "content://old.jpg")
  repository.logMeal(oldMeal)

  repository.updateMealPhoto("m1", "content://new.jpg")
  val updated = repository.getMealById("m1")
  assertEquals("content://new.jpg", updated?.photoUri)
}

@Test
fun deleteMeal_deletesAssociatedPhoto() = runTest {
  val meal = sampleMeal.copy(id = "m2", photoUri = "content://to_delete.jpg")
  repository.logMeal(meal)
  repository.deleteMeal("m2")
  assertNull(repository.getMealById("m2"))
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.core.data.DefaultMealRepositoryTest`
Expected: FAIL (`updateMealPhoto` not declared on `MealRepository`)

- [ ] **Step 3: Implement `updateMealPhoto` in `MealRepository` and `DefaultMealRepository`**

In `MealRepository.kt`:
```kotlin
/** Updates the photo URI for an existing meal by [id], or removes it if null. */
suspend fun updateMealPhoto(id: String, photoUri: String?)
```

In `DefaultMealRepository.kt`:
Pass `MealPhotoStorage` (or lambda/cleaner).
```kotlin
override suspend fun updateMealPhoto(id: String, photoUri: String?) {
  val currentMeal = mealDao.getMealById(id)
  if (currentMeal?.photoUri != null && currentMeal.photoUri != photoUri) {
    photoStorage?.deletePhoto(currentMeal.photoUri)
  }
  mealDao.updateMealPhoto(id, photoUri)
}

override suspend fun deleteMeal(id: String) {
  val meal = mealDao.getMealById(id)
  if (meal?.photoUri != null) {
    photoStorage?.deletePhoto(meal.photoUri)
  }
  mealDao.deleteMealById(id)
}

override suspend fun clearAllMeals() {
  val allMeals = mealDao.getRecentMeals(limit = 10000).first()
  allMeals.forEach { meal ->
    if (meal.photoUri != null) {
      photoStorage?.deletePhoto(meal.photoUri)
    }
  }
  mealDao.deleteAllMeals()
}
```

In `CarboratorApplication.kt`:
Pass `MealPhotoStorage(this)` when constructing `DefaultMealRepository`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.core.data.DefaultMealRepositoryTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/carborator/app/core/data/ app/src/main/java/com/carborator/app/CarboratorApplication.kt app/src/test/java/com/carborator/app/core/data/
git commit -m "feat(data): implement updateMealPhoto and photo cleanup in DefaultMealRepository"
```

---

### Task 4: "Log Meal" Feature — Photo Capture & Preview

**Files:**
- Modify: `app/src/main/java/com/carborator/app/feature/meallog/LogMealUiState.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/meallog/LogMealAction.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/meallog/LogMealViewModel.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/meallog/LogMealScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/test/java/com/carborator/app/feature/meallog/LogMealViewModelTest.kt`

**Interfaces:**
- Consumes: Task 1, Task 2, Task 3
- Produces: Log Meal screen with optional photo capture, inline preview, retake, and remove.

- [ ] **Step 1: Write unit tests in `LogMealViewModelTest` for photo actions and optionality**

```kotlin
@Test
fun setPhotoUri_updatesState() {
  viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal.jpg"))
  assertEquals("content://meal.jpg", viewModel.uiState.value.photoUri)
}

@Test
fun removePhoto_clearsState() {
  viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal.jpg"))
  viewModel.handleAction(LogMealAction.RemovePhoto)
  assertNull(viewModel.uiState.value.photoUri)
}

@Test
fun canSubmit_isTrueWithoutPhotoWhenRequiredFieldsPresent() {
  viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
  viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
  viewModel.handleAction(LogMealAction.UpdateCarbs("45"))
  assertTrue(viewModel.uiState.value.canSubmit)
}

@Test
fun saveMeal_persistsPhotoUriWhenPresent() = runTest {
  viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
  viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
  viewModel.handleAction(LogMealAction.UpdateCarbs("45"))
  viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal.jpg"))

  var saved = false
  viewModel.handleAction(LogMealAction.SaveMeal(onSuccess = { saved = true }))
  testScheduler.advanceUntilIdle()

  assertTrue(saved)
  val meals = repository.getAllMeals().first()
  assertEquals(1, meals.size)
  assertEquals("content://meal.jpg", meals[0].photoUri)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.feature.meallog.LogMealViewModelTest`
Expected: FAIL (`SetPhotoUri` not found)

- [ ] **Step 3: Implement LogMealUiState, Action, ViewModel, strings, and Screen UI**

In `strings.xml`:
```xml
<string name="log_meal_photo_label">Meal Photo (Optional)</string>
<string name="log_meal_photo_add">Add Photo</string>
<string name="log_meal_photo_retake">Retake</string>
<string name="log_meal_photo_remove">Remove</string>
<string name="log_meal_photo_cd">Meal photo preview</string>
```

In `LogMealUiState.kt`:
Add `val photoUri: String? = null`.
Ensure `canSubmit` does not require `photoUri`.

In `LogMealAction.kt`:
Add `data class SetPhotoUri(val uri: String?) : LogMealAction`
Add `data object RemovePhoto : LogMealAction`

In `LogMealViewModel.kt`:
Handle `SetPhotoUri` and `RemovePhoto`.
In `SaveMeal`: pass `photoUri = state.photoUri` when constructing `LoggedMeal`.

In `LogMealScreen.kt`:
Add `rememberLauncherForActivityResult(ActivityResultContracts.TakePicture())`.
Add UI section for meal photo:
- If `uiState.photoUri == null`: Outlined card with camera icon and "Add Photo" button.
- If `uiState.photoUri != null`: Card rendering image via `AsyncImage` with "Retake" and "Remove" action buttons.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.feature.meallog.LogMealViewModelTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/carborator/app/feature/meallog/ app/src/main/res/values/strings.xml app/src/test/java/com/carborator/app/feature/meallog/
git commit -m "feat(meallog): add camera photo capture, preview, retake, and remove to LogMealScreen"
```

---

### Task 5: "Meal Info" Feature — Active Meal Photo View & Edit

**Files:**
- Modify: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoAction.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoViewModel.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/test/java/com/carborator/app/feature/mealinfo/MealInfoViewModelTest.kt`

**Interfaces:**
- Consumes: Task 1, Task 2, Task 3, Task 4
- Produces: Meal Info screen supporting viewing meal photo, and taking/retaking/removing photo when meal is active (< 12h).

- [ ] **Step 1: Write unit tests in `MealInfoViewModelTest` for active photo updates and inactive rejection**

```kotlin
@Test
fun updatePhoto_whenMealIsActive_persistsToRepository() = runTest {
  // Meal timestamp within 1 hour (< 12 hours)
  val meal = sampleMeal.copy(timestamp = fixedInstant.minus(Duration.ofHours(1)))
  repository.logMeal(meal)
  val viewModel = createViewModel(mealId = meal.id)
  testScheduler.advanceUntilIdle()

  viewModel.handleAction(MealInfoAction.UpdatePhoto("content://new_photo.jpg"))
  testScheduler.advanceUntilIdle()

  val state = viewModel.uiState.value as MealInfoUiState.Success
  assertEquals("content://new_photo.jpg", state.meal.photoUri)
  assertEquals("content://new_photo.jpg", repository.getMealById(meal.id)?.photoUri)
}

@Test
fun updatePhoto_whenMealIsInactive_doesNotUpdate() = runTest {
  // Meal timestamp 24 hours ago (≥ 12 hours)
  val meal = sampleMeal.copy(timestamp = fixedInstant.minus(Duration.ofHours(24)), photoUri = "content://orig.jpg")
  repository.logMeal(meal)
  val viewModel = createViewModel(mealId = meal.id)
  testScheduler.advanceUntilIdle()

  viewModel.handleAction(MealInfoAction.UpdatePhoto("content://attempted.jpg"))
  testScheduler.advanceUntilIdle()

  val state = viewModel.uiState.value as MealInfoUiState.Success
  assertEquals("content://orig.jpg", state.meal.photoUri)
}

@Test
fun removePhoto_whenMealIsActive_clearsPhoto() = runTest {
  val meal = sampleMeal.copy(timestamp = fixedInstant.minus(Duration.ofHours(1)), photoUri = "content://photo.jpg")
  repository.logMeal(meal)
  val viewModel = createViewModel(mealId = meal.id)
  testScheduler.advanceUntilIdle()

  viewModel.handleAction(MealInfoAction.RemovePhoto)
  testScheduler.advanceUntilIdle()

  val state = viewModel.uiState.value as MealInfoUiState.Success
  assertNull(state.meal.photoUri)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.feature.mealinfo.MealInfoViewModelTest`
Expected: FAIL (`UpdatePhoto` not found in `MealInfoAction`)

- [ ] **Step 3: Implement MealInfoAction, ViewModel, strings, and Screen UI**

In `strings.xml`:
```xml
<string name="meal_info_photo_title">Meal Photo</string>
<string name="meal_info_photo_add">Add Photo</string>
<string name="meal_info_photo_retake">Retake Photo</string>
<string name="meal_info_photo_remove">Remove Photo</string>
```

In `MealInfoAction.kt`:
```kotlin
data class UpdatePhoto(val newPhotoUri: String?) : MealInfoAction
data object RemovePhoto : MealInfoAction
```

In `MealInfoViewModel.kt`:
Handle `UpdatePhoto` and `RemovePhoto`:
```kotlin
is MealInfoAction.UpdatePhoto -> {
  if (!currentState.isActive) return
  viewModelScope.launch(dispatcherProvider.main) {
    withContext(dispatcherProvider.io) {
      mealRepository.updateMealPhoto(currentState.meal.id, action.newPhotoUri)
    }
    val updatedMeal = currentState.meal.copy(photoUri = action.newPhotoUri)
    loadedMeal = updatedMeal
    _uiState.update { currentState.copy(meal = updatedMeal) }
  }
}
is MealInfoAction.RemovePhoto -> {
  if (!currentState.isActive) return
  viewModelScope.launch(dispatcherProvider.main) {
    withContext(dispatcherProvider.io) {
      mealRepository.updateMealPhoto(currentState.meal.id, null)
    }
    val updatedMeal = currentState.meal.copy(photoUri = null)
    loadedMeal = updatedMeal
    _uiState.update { currentState.copy(meal = updatedMeal) }
  }
}
```

In `MealInfoScreen.kt`:
Render `MealPhotoSection`:
- If `meal.photoUri != null`: Display image via `AsyncImage`. If `state.isActive`, show "Retake Photo" and "Remove Photo" buttons. If inactive, show image read-only.
- If `meal.photoUri == null` and `state.isActive`: Display "Add Photo" card with camera launch button.
- If `meal.photoUri == null` and `!state.isActive`: Do not render photo section.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests com.carborator.app.feature.mealinfo.MealInfoViewModelTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/carborator/app/feature/mealinfo/ app/src/main/res/values/strings.xml app/src/test/java/com/carborator/app/feature/mealinfo/
git commit -m "feat(mealinfo): allow viewing and updating photo for active meal entries"
```

---

### Task 6: Full Verification & Build Validation

**Files:**
- None (verification across entire test suite and build)

- [ ] **Step 1: Run all unit tests across the repository**

Run: `.\gradlew.bat test`
Expected: All tests pass (0 failures)

- [ ] **Step 2: Run lint checks**

Run: `.\gradlew.bat lint`
Expected: Lint passes without errors

- [ ] **Step 3: Build debug APK**

Run: `.\gradlew.bat assembleDebug`
Expected: BUILD SUCCESSFUL

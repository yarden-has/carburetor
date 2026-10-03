# Design Specification: Meal Photo Capture and Storage

**Date:** 2026-10-03  
**Status:** Approved  
**Topic:** Meal Photo Capture, Offline Storage, and Display for Log Meal and Active Meal Entry  

---

## 1. Overview & Objectives

This feature enables users of Carburetor to capture photos of their meals using their device's camera and attach them to meal log entries.

### Key Goals & Scope
- **Optional Photo Attachment:** Taking a picture is strictly optional; logging meals without photos remains fully supported and friction-free.
- **Log Meal Screen:** Allows users to open the camera, capture a meal photo, view an inline preview, and retake or remove the photo before saving.
- **Active Meal Management (< 12 hours):** For any meal defined as active, users can view the attached photo, add a photo if none was originally taken, or retake/remove the existing photo.
- **Historical / Inactive Meal (≥ 12 hours):** Users can view the photo in read-only mode if one exists.
- **Offline-First & Private:** Photos are stored within internal private application storage, requiring zero public gallery access or runtime storage permissions, maintaining offline reliability.

---

## 2. Architecture & Data Layer

### 2.1 File Storage & FileProvider
- **Storage Location:** `context.filesDir/meal_photos/`.
- **File Naming:** `meal_<uuid>.jpg`.
- **FileProvider Configuration:**
  - Manifest declaration: `androidx.core.content.FileProvider` with authority `${applicationId}.fileprovider`.
  - Path mapping in `res/xml/file_paths.xml`: `<files-path name="meal_photos" path="meal_photos/" />`.
- **File Management Abstraction (`MealPhotoStorage`):**
  - `createPhotoUri(): Pair<Uri, File>`: Generates a new file and returns the `content://` URI for the camera intent.
  - `deletePhoto(photoUri: String?)`: Safely deletes the file backing the URI to prevent orphaned storage leaks when meals are deleted or photos removed.

### 2.2 Domain Model
- **`LoggedMeal` (`core/model/LoggedMeal.kt`):**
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
  Pure Kotlin domain model with `photoUri` defaulting to `null` (optional).

### 2.3 Database Schema & Room Entities
- **`MealEntity` (`core/database/entity/MealEntity.kt`):**
  - Add `@ColumnInfo(name = "photo_uri") val photoUri: String? = null`.
- **`CarburetorDatabase` (`core/database/CarburetorDatabase.kt`):**
  - Version incremented from `1` to `2`.
  - Migration definition:
    ```kotlin
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE meals ADD COLUMN photo_uri TEXT DEFAULT NULL")
        }
    }
    ```
- **`MealDao` (`core/database/dao/MealDao.kt`):**
  - Add query:
    ```kotlin
    @Query("UPDATE meals SET photo_uri = :photoUri WHERE id = :id")
    suspend fun updateMealPhoto(id: String, photoUri: String?)
    ```

### 2.4 Mappers & Repository
- **`MealMappers.kt`:**
  - Update `asExternalModel()` to copy `photoUri = photoUri`.
  - Update `asEntity()` to copy `photoUri = photoUri`.
- **`MealRepository.kt`:**
  - Declare `suspend fun updateMealPhoto(id: String, photoUri: String?)`.
- **`DefaultMealRepository.kt`:**
  - Inject or instantiate `MealPhotoStorage`.
  - In `updateMealPhoto(id, photoUri)`: clean up any previously stored file if updating/removing, then execute DAO update.
  - In `deleteMeal(id)` and `clearAllMeals()`: clean up associated image files on disk.

---

## 3. UI & Presentation Layer

### 3.1 Dependencies
- Add Coil Compose (`coil-compose`) to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
- Standardized image loading using `AsyncImage` with memory cache and placeholder/error fallbacks.

### 3.2 "Log Meal" Screen
- **State (`LogMealUiState`):**
  - `photoUri: String? = null`
  - `canSubmit` logic remains:
    ```kotlin
    val canSubmit: Boolean
        get() = locationQuery.isNotBlank() && mealName.isNotBlank() && isValidCarbs && !isSaving
    ```
    (Note: `photoUri` is optional and not required for submission).
- **Actions (`LogMealAction`):**
  - `SetPhotoUri(uri: String?)`
  - `RemovePhoto`
- **UI Components:**
  - `MealPhotoSection`:
    - If `photoUri == null`: An outlined card with a camera icon and "Add Photo (Optional)" button.
    - If `photoUri != null`: Image preview with rounded corners (12.dp), aspect ratio (16:9), and "Retake" / "Remove" actions.
    - Camera launcher: `rememberLauncherForActivityResult(ActivityResultContracts.TakePicture())`.

### 3.3 "Meal Info" Screen
- **State (`MealInfoUiState.Success`):**
  - `meal: LoggedMeal` (which includes `photoUri`)
  - `isUpdatingPhoto: Boolean = false`
- **Actions (`MealInfoAction`):**
  - `UpdatePhoto(newPhotoUri: String?)`
  - `RemovePhoto`
- **UI Components:**
  - When photo exists:
    - Display image preview card via `AsyncImage`.
    - If `isActive`: Display "Retake Photo" and "Remove Photo" buttons.
    - If inactive: Display photo in read-only mode without edit buttons.
  - When no photo exists:
    - If `isActive`: Display "Add Photo (Optional)" button card to allow capturing a picture retroactively.
    - If inactive: Do not render photo section.

### 3.4 History List
- History screen meal cards remain unchanged (no photo thumbnails in history list cards as requested).

---

## 4. Error Handling & Edge Cases

1. **User cancels camera capture:** If `TakePicture` returns `false`, app deletes any newly pre-created 0-byte file and retains previous state.
2. **Missing camera application:** Camera launcher execution is safeguarded against missing activity handlers.
3. **Corrupted / Missing file on disk:** Coil `AsyncImage` error fallback renders an outline placeholder rather than crashing.
4. **Draft cancellation in Log Meal:** If user takes a photo and discards the screen without saving, the unpersisted photo file is cleaned up.

---

## 5. Verification & Testing Plan

1. **Unit Tests:**
   - `MealMappersTest`: Verify bidirectional mapping with and without `photoUri`.
   - `DefaultMealRepositoryTest`: Test photo updating, removal, and cleanup on deletion.
   - `LogMealViewModelTest`: Test adding photo, removing photo, and submitting with/without photo.
   - `MealInfoViewModelTest`: Test photo update/removal on active meal (< 12 hours) and rejection on inactive meal (≥ 12 hours).
2. **Database Verification:**
   - Validate Room migration `MIGRATION_1_2`.
3. **End-to-End Build Verification:**
   - Execute `.\gradlew.bat test` to confirm all tests pass.

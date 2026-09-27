# Design Specification: Meal History and Meal Info Screens

- **Date**: 2026-09-27
- **Project**: Carburetor (Android / Jetpack Compose)
- **Status**: Approved Design

---

## 1. Overview & Goals

This specification defines the architecture, data layer, navigation, and user interface for two core screens in **Carburetor**:
1. **History Screen (`HistoryScreen`)**: The new main/landing screen of the application. Displays a chronological, scrollable feed of all logged meals, highlights "active" meals (logged within the last 12 hours), provides real-time search filtering across location and meal name, and features a Floating Action Button to log a new meal.
2. **Meal Info Screen (`MealInfoScreen`)**: Inspects complete details for a specific meal entry. If the meal is active (< 12 hours), provides an inline text field to edit notes with an explicit "Save Note" action. Also displays a list of other past logs matching the same `(location, meal name)` pair, allowing users to inspect previous instances of the same meal.

---

## 2. Architecture & Data Flow

The feature adheres to **Clean Architecture** with **Unidirectional Data Flow (UDF)**:

```
┌────────────────────────────────────────────────────────┐
│                        UI Layer                        │
│   HistoryScreen   ◄─── StateFlow ◄─── HistoryViewModel │
│   MealInfoScreen  ◄─── StateFlow ◄─── MealInfoViewModel│
└───────────────────────────┬────────────────────────────┘
                            │ Calls
┌───────────────────────────▼────────────────────────────┐
│                      Data Layer                        │
│                     MealRepository                     │
│               DefaultMealRepository                    │
└───────────────────────────┬────────────────────────────┘
                            │ Queries
┌───────────────────────────▼────────────────────────────┐
│                    Room Database                       │
│                       MealDao                          │
└────────────────────────────────────────────────────────┘
```

---

## 3. Data & Storage Layer

### 3.1 Room DAO Updates (`MealDao.kt`)
Add queries for search filtering (by name and location) and retrieving entries for the same meal:

```kotlin
@Query("""
  SELECT * FROM meals 
  WHERE (:query = '' 
     OR normalized_name LIKE '%' || :query || '%' 
     OR normalized_location_name LIKE '%' || :query || '%')
  ORDER BY timestamp_epoch_millis DESC
""")
fun searchMealsByNameAndLocation(query: String): Flow<List<MealEntity>>

@Query("""
  SELECT * FROM meals
  WHERE normalized_location_name = :normalizedLocation 
    AND normalized_name = :normalizedName 
    AND id != :excludeId
  ORDER BY timestamp_epoch_millis DESC
""")
fun getMatchingPastEntries(
  normalizedLocation: String,
  normalizedName: String,
  excludeId: String,
): Flow<List<MealEntity>>

@Query("UPDATE meals SET notes = :notes, normalized_notes = :normalizedNotes WHERE id = :id")
suspend fun updateMealNotes(id: String, notes: String, normalizedNotes: String)
```

### 3.2 Repository Interface Updates (`MealRepository.kt`)
```kotlin
interface MealRepository {
  fun getAllMeals(limit: Int = 100, offset: Int = 0): Flow<List<LoggedMeal>>
  fun getMealsBetween(start: Instant, end: Instant): Flow<List<LoggedMeal>>
  fun searchMeals(query: String): Flow<List<LoggedMeal>>
  fun searchMealsByNameAndLocation(query: String): Flow<List<LoggedMeal>>
  suspend fun getMealById(id: String): LoggedMeal?
  fun getLocationSuggestions(query: String): Flow<List<MealLocation>>
  fun getPastMealsForLocation(locationName: String, query: String = ""): Flow<List<String>>
  fun getMatchingPastEntries(locationName: String, mealName: String, excludeId: String): Flow<List<LoggedMeal>>
  suspend fun updateMealNotes(id: String, notes: String)
  suspend fun logMeal(meal: LoggedMeal)
  suspend fun deleteMeal(id: String)
  suspend fun clearAllMeals()
}
```

### 3.3 DefaultMealRepository Implementation
- Normalize search queries and notes using `Normalizer.normalize(..., Normalizer.Form.NFD)`.
- Dispatch Room calls on `dispatcherProvider.io`.
- Map between `MealEntity` and pure Kotlin domain model `LoggedMeal`.

---

## 4. Navigation Layer (`NavigationKeys.kt` & `Navigation.kt`)

### 4.1 Route Keys
Replace placeholder `Main` with `History`:
```kotlin
@Serializable data object History : NavKey
@Serializable data object LogMeal : NavKey
@Serializable data class MealInfo(val mealId: String) : NavKey
```

### 4.2 Backstack Handling
- Default backstack starts with `History`.
- `History` -> `LogMeal`: pushes `LogMeal`; on save or cancel, pops back to `History`.
- `History` -> `MealInfo(id)`: pushes `MealInfo(id)`.
- `MealInfo(id)` -> `MealInfo(otherId)`: pushes `MealInfo(otherId)`; back navigation pops to previous `MealInfo`.
- Back navigation from `History` exits the app.

---

## 5. UI Layer Specification

### 5.1 History Screen (`feature/history/`)

#### UI State
```kotlin
@Immutable
data class MealHistoryItem(
  val meal: LoggedMeal,
  val isActive: Boolean,
  val formattedTime: String,
  val formattedRelativeTime: String,
)

@Immutable
sealed interface HistoryUiState {
  data object Loading : HistoryUiState
  data class Success(
    val meals: List<MealHistoryItem>,
    val searchQuery: String = "",
  ) : HistoryUiState
  data class Error(val throwable: Throwable) : HistoryUiState
}
```

#### User Actions (`HistoryAction`)
```kotlin
sealed interface HistoryAction {
  data class UpdateSearchQuery(val query: String) : HistoryAction
  data object ClearSearchQuery : HistoryAction
}
```

#### Active Status Logic
A meal is active if:
```kotlin
Duration.between(meal.timestamp, Instant.now()).abs().toHours() < 12
```
Active cards display:
- `ACTIVE` badge with `BrandAmber` container/border and glowing accent.
- Relative elapsed time (e.g., `Logged 2h ago`).
- Primary highlighted elevation and border.

#### Layout Structure
- **Top App Bar / Search Bar**: Search input with magnifying glass icon and clear button `(X)`. Instant live filtering with a 150ms debounce.
- **Scrollable List (`LazyColumn`)**:
  - Displays `MealHistoryCard` items with:
    - Meal Name (bold title)
    - Location badge with location pin icon
    - Carbs pill badge (e.g. `45g carbs`)
    - Timestamp (e.g. `Today, 12:45 PM` or `Sep 25, 8:15 PM`)
    - Active badge (if < 12h)
- **Empty State**:
  - If no meals exist at all: prompt to log the first meal.
  - If no search results match query: `"No meals matching '{query}'"`.
- **Floating Action Button**:
  - Anchored at bottom end, colored `BrandAmber`, text `"+ Log Meal"` (or icon on smaller screens), navigates to `LogMeal`.

---

### 5.2 Meal Info Screen (`feature/mealinfo/`)

#### UI State
```kotlin
@Immutable
sealed interface MealInfoUiState {
  data object Loading : MealInfoUiState
  data object NotFound : MealInfoUiState
  data class Success(
    val meal: LoggedMeal,
    val isActive: Boolean,
    val formattedTimestamp: String,
    val notesInput: String,
    val isNotesDirty: Boolean,
    val isSavingNotes: Boolean,
    val relatedPastEntries: List<LoggedMeal>,
  ) : MealInfoUiState
}
```

#### User Actions (`MealInfoAction`)
```kotlin
sealed interface MealInfoAction {
  data class UpdateNotes(val newNotes: String) : MealInfoAction
  data object SaveNotes : MealInfoAction
  data object DiscardNotes : MealInfoAction
}
```

#### Inline Note Editing Behavior
1. If `isActive == true`:
   - Notes are presented in an `OutlinedTextField`.
   - `isNotesDirty` is true when `notesInput != meal.notes`.
   - When dirty, a styled **"Save Note"** button is enabled in `BrandAmber`.
   - Tapping "Save Note" triggers `MealRepository.updateMealNotes(meal.id, notesInput)` and updates `meal.notes`.
2. If `isActive == false`:
   - Notes field is read-only / styled informational text container.
   - Accompanying caption: `"Logged over 12 hours ago • Notes finalized"`.

#### Related Past Entries Section
- Displays section header: `"Other Entries for This Meal"`.
- Lists cards representing other meals where `normalized_location_name == current.normalized_location_name` AND `normalized_name == current.normalized_name` AND `id != current.id`.
- Each card shows: date/time, carbs grams, and a short snippet of notes if present.
- Tapping a card triggers navigation callback: `onNavigateToMeal(otherMeal.id)`.
- If no other entries exist: section displays `"No previous entries found for this meal"`.

---

## 6. Design System, Internationalization & Accessibility

1. **Brand Tokens**:
   - Background: `BrandCharcoal` (`#18181B`)
   - Surface/Cards: `BrandCharcoalSurface` (`#27272A`)
   - Accent/Active Badges: `BrandAmber` (`#F59E0B`), `BrandOrange` (`#EA580C`)
   - Neutral/Text: `EngineWhite` (`#FFFFFF`), `EngineSlate` (`#94A3B8`)
2. **Zero-Emoji Rule**:
   - Zero emojis in all copy, UI elements, and badges (enforced by design doctrine). Uses Material vector icons (`Place`, `Search`, `Close`, `Add`, `History`, `ArrowBack`).
3. **i18n & Bidirectional (RTL/LTR) Support**:
   - All strings externalized to `res/values/strings.xml`.
   - Full Unicode text support in notes, names, and search.
   - TextDirection follows content (`TextDirection.Content`).
   - RTL preview included.

---

## 7. Testing Strategy

1. **Unit Tests**:
   - `HistoryViewModelTest`: Verify state transitions, search query filtering, and active meal calculation (meals < 12h vs >= 12h).
   - `MealInfoViewModelTest`: Verify loading meal by ID, note editing dirty state tracking, saving notes, and loading related entries.
   - `DefaultMealRepositoryTest`: Verify `searchMealsByNameAndLocation`, `getMatchingPastEntries`, and `updateMealNotes`.
2. **Dao Tests**:
   - `MealDaoTest`: Verify Room query behavior for search filtering and past entry retrieval with exclusions.
3. **Compose Previews**:
   - Light and Dark mode previews for `HistoryScreen` and `MealInfoScreen`.
   - RTL preview for Hebrew/Arabic.
   - Active vs Inactive states previewed.

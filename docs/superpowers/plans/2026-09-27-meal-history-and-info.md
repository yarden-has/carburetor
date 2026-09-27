# Meal History and Meal Info Screens Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement the History screen as the main landing screen of Carburetor with real-time search filtering and active status badges, and implement the Meal Info screen with inline note editing for active meals and cross-referencing for past occurrences of the same meal.

**Architecture:** Clean Architecture with Unidirectional Data Flow (UDF). Room database streams reactive Flows to `MealRepository`, which are transformed by `HistoryViewModel` and `MealInfoViewModel` into immutable `@Immutable` UI states collected via `collectAsStateWithLifecycle()` in Jetpack Compose screens routed through Navigation 3.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Android Navigation 3, Room, Kotlinx Coroutines & Flow, JUnit 4, Turbine / `kotlinx-coroutines-test`.

**Spec:** [`docs/superpowers/specs/2026-09-27-meal-history-and-info-design.md`](file:///C:/Projects/carburetor/docs/superpowers/specs/2026-09-27-meal-history-and-info-design.md)

## Global Constraints

- Android target SDK 36, min SDK 26, modern Jetpack Compose Material 3.
- Offline-first Room persistence.
- Zero-emoji rule across all UI, copy, tags, and code (enforced by design doctrine).
- Externalize all user-facing strings to `res/values/strings.xml`.
- Full Unicode support and diacritic-insensitive search matching (`Normalizer.normalize`).
- Support bidirectional layouts (RTL/LTR) with logical alignment and content text direction.
- All tests must pass before declaring work complete (`.\gradlew.bat test`).

## Review Focus

1. **Active Meal Threshold Boundary**: A meal logged exactly 12 hours ago (or crossing the threshold while viewing) should be accurately classified without crash.
2. **Search Normalization**: Accented characters (e.g., "Café", "Naïve") and Unicode text (e.g. Hebrew/Arabic) in meal name or location must match cleanly and diacritic-insensitively.
3. **Notes Persistence & Dirty Tracking**: Editing notes on an active meal must only enable the save button when dirty, persist cleanly to SQLite, and immediately update the UI state.
4. **Self-Exclusion in Related Entries**: The related past entries list for `(location, name)` must never display the currently viewed meal ID itself.
5. **Backstack Continuity**: Navigating through chained related meals (`MealInfo` -> `MealInfo`) must preserve a consistent backstack allowing the user to navigate back safely to `History`.

---

### Task 1: Update DAO & Database Queries

**Files:**
- Modify: `app/src/main/java/com/carborator/app/core/database/dao/MealDao.kt`
- Test: `app/src/test/java/com/carborator/app/core/database/mapper/MealMappersTest.kt` (or create Room DAO test)

**Interfaces:**
- Produces:
  - `MealDao.searchMealsByNameAndLocation(query: String): Flow<List<MealEntity>>`
  - `MealDao.getMatchingPastEntries(normalizedLocation: String, normalizedName: String, excludeId: String): Flow<List<MealEntity>>`
  - `MealDao.updateMealNotes(id: String, notes: String, normalizedNotes: String)`

- [ ] **Step 1: Add new query methods to `MealDao.kt`**
  - Add `searchMealsByNameAndLocation(query: String)` filtering `normalized_name` and `normalized_location_name`.
  - Add `getMatchingPastEntries(normalizedLocation: String, normalizedName: String, excludeId: String)` ordered by `timestamp_epoch_millis DESC`.
  - Add `@Query("UPDATE meals SET notes = :notes, normalized_notes = :normalizedNotes WHERE id = :id") suspend fun updateMealNotes(...)`.

- [ ] **Step 2: Verify project compiles**
  Run: `.\gradlew.bat compileDebugKotlin`
  Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/core/database/dao/MealDao.kt
  git commit -m "feat(data): add search and matching meal queries to MealDao"
  ```

---

### Task 2: Extend MealRepository & DefaultMealRepository

**Files:**
- Modify: `app/src/main/java/com/carborator/app/core/data/MealRepository.kt`
- Modify: `app/src/main/java/com/carborator/app/core/data/DefaultMealRepository.kt`
- Test: `app/src/test/java/com/carborator/app/core/data/DefaultMealRepositoryTest.kt`

**Interfaces:**
- Consumes: `MealDao` methods from Task 1.
- Produces:
  - `MealRepository.searchMealsByNameAndLocation(query: String): Flow<List<LoggedMeal>>`
  - `MealRepository.getMatchingPastEntries(locationName: String, mealName: String, excludeId: String): Flow<List<LoggedMeal>>`
  - `MealRepository.updateMealNotes(id: String, notes: String)`

- [ ] **Step 1: Write failing unit tests in `DefaultMealRepositoryTest.kt`**
  - Test `searchMealsByNameAndLocation` normalizes query and delegates to DAO.
  - Test `getMatchingPastEntries` normalizes location and name, maps entities to domain models.
  - Test `updateMealNotes` normalizes notes and delegates to DAO.

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat test --tests "com.carborator.app.core.data.DefaultMealRepositoryTest"`
  Expected: Compilation failure or method not found.

- [ ] **Step 3: Implement methods in `MealRepository` and `DefaultMealRepository`**
  - Implement normalization using `normalizeForSearch()`.
  - Route through `dispatcherProvider.io`.

- [ ] **Step 4: Run test to verify it passes**
  Run: `.\gradlew.bat test --tests "com.carborator.app.core.data.DefaultMealRepositoryTest"`
  Expected: Tests pass.

- [ ] **Step 5: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/core/data/MealRepository.kt app/src/main/java/com/carborator/app/core/data/DefaultMealRepository.kt app/src/test/java/com/carborator/app/core/data/DefaultMealRepositoryTest.kt
  git commit -m "feat(data): implement search and matching entry operations in MealRepository"
  ```

---

### Task 3: Navigation Keys & String Resources

**Files:**
- Modify: `app/src/main/java/com/carborator/app/NavigationKeys.kt`
- Modify: `app/src/main/res/values/strings.xml`

**Interfaces:**
- Produces:
  - `@Serializable data object History : NavKey`
  - `@Serializable data class MealInfo(val mealId: String) : NavKey`
  - New translatable strings for history, search, active badge, notes editing, and related meals.

- [ ] **Step 1: Update `NavigationKeys.kt`**
  - Define `data object History : NavKey`
  - Define `data class MealInfo(val mealId: String) : NavKey`
  - Keep `@Serializable data object LogMeal : NavKey`

- [ ] **Step 2: Add strings in `strings.xml`**
  - History screen titles: `history_title`, `history_search_hint`, `history_empty_title`, `history_empty_desc`, `history_no_search_results`, `history_active_badge`, `history_logged_relative_time`.
  - Meal info screen: `meal_info_title`, `meal_info_carbs_label`, `meal_info_notes_label`, `meal_info_notes_hint`, `meal_info_save_note`, `meal_info_note_saved`, `meal_info_notes_finalized`, `meal_info_related_title`, `meal_info_related_empty`, `meal_info_not_found`.

- [ ] **Step 3: Run unit tests to ensure nothing broken**
  Run: `.\gradlew.bat test`
  Expected: Tests pass.

- [ ] **Step 4: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/NavigationKeys.kt app/src/main/res/values/strings.xml
  git commit -m "feat(nav): define History and MealInfo nav keys and string resources"
  ```

---

### Task 4: History ViewModel & UiState

**Files:**
- Create: `app/src/main/java/com/carborator/app/feature/history/HistoryUiState.kt`
- Create: `app/src/main/java/com/carborator/app/feature/history/HistoryAction.kt`
- Create: `app/src/main/java/com/carborator/app/feature/history/HistoryViewModel.kt`
- Test: `app/src/test/java/com/carborator/app/feature/history/HistoryViewModelTest.kt`

**Interfaces:**
- Consumes: `MealRepository.getAllMeals`, `MealRepository.searchMealsByNameAndLocation`.
- Produces:
  - `HistoryViewModel.uiState: StateFlow<HistoryUiState>`
  - `HistoryViewModel.handleAction(action: HistoryAction)`

- [ ] **Step 1: Write failing unit test in `HistoryViewModelTest.kt`**
  - Verify initial state is `Loading`.
  - Verify meals emit as `Success` with proper `isActive` flag (true if < 12h, false if >= 12h).
  - Verify updating search query filters the results.
  - Verify clearing search query resets filter.

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat test --tests "com.carborator.app.feature.history.HistoryViewModelTest"`
  Expected: Classes do not exist / compile error.

- [ ] **Step 3: Implement `HistoryUiState`, `HistoryAction`, and `HistoryViewModel`**
  - Implement debounced search query stream combined with repository flow.
  - Compute active state based on `Duration.between(meal.timestamp, Instant.now()).abs().toHours() < 12`.
  - Format times using localized `DateTimeFormatter`.

- [ ] **Step 4: Run test to verify it passes**
  Run: `.\gradlew.bat test --tests "com.carborator.app.feature.history.HistoryViewModelTest"`
  Expected: Tests pass.

- [ ] **Step 5: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/feature/history/ app/src/test/java/com/carborator/app/feature/history/
  git commit -m "feat(history): implement HistoryViewModel and UiState with unit tests"
  ```

---

### Task 5: History Screen UI Composables

**Files:**
- Create: `app/src/main/java/com/carborator/app/feature/history/HistoryScreen.kt`

**Interfaces:**
- Consumes: `HistoryViewModel`, `HistoryUiState`, `HistoryAction`.
- Produces:
  - `HistoryRoute(onLogMealClick: () -> Unit, onMealClick: (String) -> Unit)`
  - `HistoryScreen(uiState: HistoryUiState, onAction: (HistoryAction) -> Unit, ...)`
  - Previews: Content, Active Card, Empty, Search, Dark Mode, RTL.

- [ ] **Step 1: Implement `HistoryScreen.kt`**
  - Search bar with clear button at top.
  - `LazyColumn` showing `MealHistoryCard` with:
    - Meal name, Location chip, Carbs badge, Formatted time.
    - Prominent `ACTIVE` pill badge (amber outline, container) when `isActive == true`.
  - Floating Action Button `+ Log Meal` anchored at bottom end.
  - Accessible click target on each meal card calling `onMealClick(meal.id)`.
  - Compose Previews (Light, Dark, RTL, Empty).

- [ ] **Step 2: Verify build and unit tests**
  Run: `.\gradlew.bat compileDebugKotlin test`
  Expected: BUILD SUCCESSFUL, all tests pass.

- [ ] **Step 3: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/feature/history/HistoryScreen.kt
  git commit -m "feat(history): create HistoryScreen Compose UI with cards and active status"
  ```

---

### Task 6: Meal Info ViewModel & UiState

**Files:**
- Create: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoUiState.kt`
- Create: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoAction.kt`
- Create: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoViewModel.kt`
- Test: `app/src/test/java/com/carborator/app/feature/mealinfo/MealInfoViewModelTest.kt`

**Interfaces:**
- Consumes: `MealRepository.getMealById`, `MealRepository.getMatchingPastEntries`, `MealRepository.updateMealNotes`.
- Produces:
  - `MealInfoViewModel.uiState: StateFlow<MealInfoUiState>`
  - `MealInfoViewModel.handleAction(action: MealInfoAction)`

- [ ] **Step 1: Write failing unit test in `MealInfoViewModelTest.kt`**
  - Verify loading meal by ID produces `Success` state.
  - Verify unknown ID produces `NotFound` state.
  - Verify `isNotesDirty` is true when notes text changes.
  - Verify `SaveNotes` updates repository and resets dirty state.
  - Verify related entries are loaded matching location and name.

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat test --tests "com.carborator.app.feature.mealinfo.MealInfoViewModelTest"`
  Expected: Classes do not exist / compile error.

- [ ] **Step 3: Implement `MealInfoUiState`, `MealInfoAction`, and `MealInfoViewModel`**
  - Fetch meal by ID and stream matching past entries.
  - Manage notes input state, dirty flag, and saving status.

- [ ] **Step 4: Run test to verify it passes**
  Run: `.\gradlew.bat test --tests "com.carborator.app.feature.mealinfo.MealInfoViewModelTest"`
  Expected: Tests pass.

- [ ] **Step 5: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/feature/mealinfo/ app/src/test/java/com/carborator/app/feature/mealinfo/
  git commit -m "feat(mealinfo): implement MealInfoViewModel and UiState with unit tests"
  ```

---

### Task 7: Meal Info Screen UI Composables

**Files:**
- Create: `app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoScreen.kt`

**Interfaces:**
- Consumes: `MealInfoViewModel`, `MealInfoUiState`, `MealInfoAction`.
- Produces:
  - `MealInfoRoute(mealId: String, onBack: () -> Unit, onNavigateToMeal: (String) -> Unit)`
  - `MealInfoScreen(uiState: MealInfoUiState, onAction: (MealInfoAction) -> Unit, ...)`
  - Previews: Active meal (editable notes), Inactive meal (finalized notes), Empty related entries.

- [ ] **Step 1: Implement `MealInfoScreen.kt`**
  - Top app bar with back navigation arrow and title.
  - Hero header with meal title, location chip, time, and glowing `ACTIVE` badge if active.
  - Carbohydrates Hero Card displaying grams in large bold text (`45g carbs`).
  - Inline Notes Section:
    - If `isActive`: `OutlinedTextField` for notes with "Save Note" button enabled when dirty.
    - If inactive: Read-only container with "Notes finalized" tag.
  - Related Entries Section:
    - Header "Other Entries for This Meal".
    - Cards showing date, carbs, and notes snippet.
    - Tapping a card invokes `onNavigateToMeal(otherMeal.id)`.
  - Compose Previews (Light, Dark, RTL, Active vs Inactive).

- [ ] **Step 2: Verify build and unit tests**
  Run: `.\gradlew.bat compileDebugKotlin test`
  Expected: BUILD SUCCESSFUL, all tests pass.

- [ ] **Step 3: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/feature/mealinfo/MealInfoScreen.kt
  git commit -m "feat(mealinfo): create MealInfoScreen UI with inline note editing and related entries"
  ```

---

### Task 8: Navigation Wiring & Main Screen Replacement

**Files:**
- Modify: `app/src/main/java/com/carborator/app/Navigation.kt`
- Modify/Remove: Outdated `app/src/main/java/com/carborator/app/ui/main/MainScreen.kt` and tests (replace root route with `HistoryRoute`)

**Interfaces:**
- Consumes: `HistoryRoute`, `LogMealRoute`, `MealInfoRoute`, Navigation 3 backstack.
- Produces: Updated `MainNavigation()` with `History`, `LogMeal`, `MealInfo`.

- [ ] **Step 1: Update `Navigation.kt`**
  - Set starting key to `History`.
  - Add `entry<History>` rendering `HistoryRoute` (handles `onLogMealClick` -> add `LogMeal`, `onMealClick` -> add `MealInfo(id)`).
  - Add `entry<MealInfo>` rendering `MealInfoRoute` (handles `onBack` -> pop, `onNavigateToMeal` -> add `MealInfo(otherId)`).
  - Retain `entry<LogMeal>` popping on save or back.

- [ ] **Step 2: Clean up obsolete placeholder tests**
  - Update any instrumented/unit tests referencing old `Main` nav key to `History`.

- [ ] **Step 3: Run all unit and build verification**
  Run: `.\gradlew.bat test assembleDebug`
  Expected: BUILD SUCCESSFUL, all tests pass.

- [ ] **Step 4: Commit**
  ```bash
  git add app/src/main/java/com/carborator/app/Navigation.kt app/src/
  git commit -m "feat(nav): wire History and MealInfo into Navigation 3 backstack"
  ```

---

### Task 9: Full Verification & QA Gate

**Files:**
- Repository-wide test & lint verification.

- [ ] **Step 1: Run unit tests**
  Run: `.\gradlew.bat test`
  Expected: All unit tests pass.

- [ ] **Step 2: Run Android lint**
  Run: `.\gradlew.bat lint`
  Expected: No fatal errors or unresolved resources.

- [ ] **Step 3: Build Debug APK**
  Run: `.\gradlew.bat assembleDebug`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Final commit / tag**
  ```bash
  git status
  ```

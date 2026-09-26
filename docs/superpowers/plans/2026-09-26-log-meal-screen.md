# Log Meal Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the "Log Meal" screen for Carburetor allowing Type 1 Diabetic users to log meal location with fuzzy-search, contextual past meal suggestions, direct numeric carbohydrate entry, optional description notes, and timestamp adjustment, with full offline support and internationalization (Unicode & RTL).

**Architecture:** Clean Architecture with Unidirectional Data Flow (UDF). Domain models in `core/model`, repository in `core/data`, UI layer in `feature/meallog` with stateless Composables observed via ViewModel and `StateFlow`, hosted in Navigation 3.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Navigation 3, Kotlin Coroutines/Flow, JUnit 4, kotlinx-coroutines-test.

**Spec:** [`docs/superpowers/specs/2026-09-26-log-meal-screen-design.md`](file:///C:/Projects/carbing/docs/superpowers/specs/2026-09-26-log-meal-screen-design.md)

## Global Constraints

- **Offline-First**: All data structures and operations function locally without network dependencies.
- **Full Unicode & i18n Support**: All text fields accept arbitrary non-English UTF-8 Unicode characters without byte-length or ASCII constraints.
- **RTL/LTR Layout Adaptability**: Composables use logical direction properties (`start`/`end`), dynamic text direction (`TextDirection.Content`), and RTL layout mirroring.
- **Clinical Safety Rule**: Previous meal suggestions provide **meal titles only**; carbohydrate counts are **never auto-inferred or pre-filled**.
- **Modern Android & Tooling**: Gradle versions managed in `libs.versions.toml`, Material 3 components, Compose state hoisting.
- **Verification Rule**: All unit tests must pass via `.\gradlew.bat test` before marking tasks complete.

## Review Focus

1. **Diacritic & Accent Invariance**: Fuzzy searching `cafe` must match `Café` using Unicode NFD normalization.
2. **Localized Numeric Digits**: Entering Arabic-Indic digits (e.g., `٤٥`) or international digit characters must parse into valid integers (`45`).
3. **Carbohydrate Input Bounds**: Zero (`0`), negative values (`-5`), and numbers exceeding `999` must not allow submission (`canSubmit = false`).
4. **Clinical Safety Guarantee**: Selecting a previous meal from history must populate `mealName` but strictly keep `carbsInput` empty.
5. **Location Context Switching**: Selecting Location A, viewing its meal suggestions, and switching to Location B must dynamically swap the suggestions to Location B's history.

---

### Task 1: Domain Models & Core Meal Repository Interface

**Files:**
- Create: `app/src/main/java/com/carburetor/app/core/model/MealLocation.kt`
- Create: `app/src/main/java/com/carburetor/app/core/model/LoggedMeal.kt`
- Create: `app/src/main/java/com/carburetor/app/core/data/MealRepository.kt`
- Create: `app/src/main/java/com/carburetor/app/core/data/DefaultMealRepository.kt`
- Test: `app/src/test/java/com/carburetor/app/core/data/DefaultMealRepositoryTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  data class MealLocation(val id: String, val name: String, val visitCount: Int = 1, val lastVisited: Instant = Instant.now())
  data class LoggedMeal(val id: String, val locationName: String, val name: String, val carbsGrams: Int, val notes: String = "", val timestamp: Instant = Instant.now())
  interface MealRepository {
      fun getLocationSuggestions(query: String): Flow<List<MealLocation>>
      fun getPastMealsForLocation(locationName: String): Flow<List<String>>
      suspend fun logMeal(meal: LoggedMeal)
  }
  ```

- [ ] **Step 1: Write failing unit test for `DefaultMealRepository`**
  Test fuzzy search with diacritics (`cafe` matches `Café`), past meal retrieval by location, and saving a meal.
  File: `app/src/test/java/com/carburetor/app/core/data/DefaultMealRepositoryTest.kt`

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat test --tests "com.carburetor.app.core.data.DefaultMealRepositoryTest"`
  Expected: Compilation failure (classes not found).

- [ ] **Step 3: Implement domain models and `DefaultMealRepository`**
  - Implement `MealLocation` and `LoggedMeal` in `app/src/main/java/com/carburetor/app/core/model/`.
  - Implement `MealRepository` and `DefaultMealRepository` with Unicode NFD normalization in `app/src/main/java/com/carburetor/app/core/data/`.

- [ ] **Step 4: Run test to verify it passes**
  Run: `.\gradlew.bat test --tests "com.carburetor.app.core.data.DefaultMealRepositoryTest"`
  Expected: PASS.

- [ ] **Step 5: Commit**
  ```powershell
  git add app/src/main/java/com/carburetor/app/core/model app/src/main/java/com/carburetor/app/core/data app/src/test/java/com/carburetor/app/core/data
  git commit -m "feat(core): add meal domain models and repository interface"
  ```

---

### Task 2: Log Meal UI State, Actions & ViewModel

**Files:**
- Create: `app/src/main/java/com/carburetor/app/feature/meallog/LogMealUiState.kt`
- Create: `app/src/main/java/com/carburetor/app/feature/meallog/LogMealAction.kt`
- Create: `app/src/main/java/com/carburetor/app/feature/meallog/LogMealViewModel.kt`
- Test: `app/src/test/java/com/carburetor/app/feature/meallog/LogMealViewModelTest.kt`

**Interfaces:**
- Consumes: `MealRepository`, `MealLocation`, `LoggedMeal`, `DispatcherProvider`
- Produces:
  ```kotlin
  data class LogMealUiState(
      val locationQuery: String = "",
      val selectedLocation: MealLocation? = null,
      val locationSuggestions: List<MealLocation> = emptyList(),
      val isLocationDropdownExpanded: Boolean = false,
      val mealName: String = "",
      val pastMealSuggestions: List<String> = emptyList(),
      val isMealNameDropdownExpanded: Boolean = false,
      val carbsInput: String = "",
      val notes: String = "",
      val timestamp: Instant = Instant.now(),
      val isDatePickerVisible: Boolean = false,
      val isSaving: Boolean = false,
      val errorMessage: String? = null
  ) {
      val isValidCarbs: Boolean
      val canSubmit: Boolean
  }
  class LogMealViewModel(mealRepository: MealRepository, dispatcherProvider: DispatcherProvider) : ViewModel() {
      val uiState: StateFlow<LogMealUiState>
      fun handleAction(action: LogMealAction)
  }
  ```

- [ ] **Step 1: Write failing unit tests for `LogMealViewModel`**
  Cover:
  - Initial state defaults (timestamp now, empty inputs, `canSubmit = false`).
  - Location query updating suggestions via fuzzy search.
  - Selecting location triggers past meal suggestions for that location.
  - Selecting a past meal sets `mealName` and **leaves `carbsInput` empty** (clinical safety).
  - Direct numeric carb input and localized digit parsing (`٤٥` -> `45`).
  - Carbs nudges (`+5`, `-5`) with floor at 0.
  - `canSubmit` validation rules (non-empty Location, non-empty Name, positive Carbs).
  - Saving meal creates `LoggedMeal` and completes successfully.
  File: `app/src/test/java/com/carburetor/app/feature/meallog/LogMealViewModelTest.kt`

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat test --tests "com.carburetor.app.feature.meallog.LogMealViewModelTest"`
  Expected: Compilation failure (classes not found).

- [ ] **Step 3: Implement `LogMealUiState`, `LogMealAction`, and `LogMealViewModel`**
  - Implement immutable state and actions in `feature/meallog/`.
  - Implement ViewModel observing repository flows, handling actions, and exposing `uiState` via `stateIn`.

- [ ] **Step 4: Run test to verify it passes**
  Run: `.\gradlew.bat test --tests "com.carburetor.app.feature.meallog.LogMealViewModelTest"`
  Expected: PASS.

- [ ] **Step 5: Commit**
  ```powershell
  git add app/src/main/java/com/carburetor/app/feature/meallog app/src/test/java/com/carburetor/app/feature/meallog
  git commit -m "feat(meallog): add LogMealViewModel, UiState, and unit tests"
  ```

---

### Task 3: Externalized String Resources & Localization Tokens

**Files:**
- Modify: `app/src/main/res/values/strings.xml`

**Interfaces:**
- Produces: String resources for title, labels, placeholders, units, and buttons:
  `log_meal_title`, `log_meal_location_label`, `log_meal_location_hint`, `log_meal_name_label`, `log_meal_name_hint`, `log_meal_carbs_label`, `log_meal_unit_grams`, `log_meal_notes_label`, `log_meal_notes_hint`, `log_meal_action_save`, `log_meal_timestamp_format`, `log_meal_change_location`.

- [ ] **Step 1: Add all Log Meal string resources to `strings.xml`**
  File: `app/src/main/res/values/strings.xml`

- [ ] **Step 2: Verify resources compile**
  Run: `.\gradlew.bat compileDebugKotlin`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**
  ```powershell
  git add app/src/main/res/values/strings.xml
  git commit -m "feat(res): add string resources for Log Meal screen"
  ```

---

### Task 4: Compose UI Implementation for Log Meal Screen

**Files:**
- Create: `app/src/main/java/com/carburetor/app/feature/meallog/LogMealScreen.kt`

**Interfaces:**
- Consumes: `LogMealUiState`, `LogMealAction`, `LogMealViewModel`
- Produces:
  ```kotlin
  @Composable
  fun LogMealRoute(
      onBack: () -> Unit,
      onMealSaved: () -> Unit,
      viewModel: LogMealViewModel = viewModel(...)
  )
  @Composable
  fun LogMealScreen(
      uiState: LogMealUiState,
      onAction: (LogMealAction) -> Unit,
      onBack: () -> Unit,
      modifier: Modifier = Modifier
  )
  ```

- [ ] **Step 1: Implement `LogMealScreen` and `LogMealRoute`**
  - TopAppBar with back arrow and timestamp chip.
  - Location input with active fuzzy search suggestions & frequent location chips.
  - Contextual past meal suggestions dropdown for selected location.
  - Carb Hero Card with direct numeric `OutlinedTextField` (`KeyboardType.Number`), unit suffix, and optional `±5g/10g` nudges.
  - Optional multi-line notes `OutlinedTextField` (`TextDirection.Content`).
  - Sticky full-width "Save Meal Log" button.
  - Previews: Content, RTL (Hebrew/Arabic), Dark Theme, Empty State.

- [ ] **Step 2: Verify Compose compilation and tests**
  Run: `.\gradlew.bat compileDebugKotlin`
  Run: `.\gradlew.bat test`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**
  ```powershell
  git add app/src/main/java/com/carburetor/app/feature/meallog/LogMealScreen.kt
  git commit -m "feat(meallog): implement LogMealScreen composables with previews"
  ```

---

### Task 5: Navigation 3 Route Wiring & Entry Point

**Files:**
- Create: `app/src/main/java/com/carburetor/app/feature/meallog/LogMealNavigation.kt`
- Modify: `app/src/main/java/com/carburetor/app/Navigation.kt`
- Modify: `app/src/main/java/com/carburetor/app/ui/main/MainScreen.kt`

**Interfaces:**
- Produces: `data object LogMeal : NavKey` destination
- Consumes: `NavDisplay`, `rememberNavBackStack`

- [ ] **Step 1: Define `LogMeal` NavKey and route provider**
  File: `app/src/main/java/com/carburetor/app/feature/meallog/LogMealNavigation.kt`

- [ ] **Step 2: Wire `LogMeal` into `MainNavigation` in `Navigation.kt`**
  Add entry for `LogMeal` NavKey to display `LogMealRoute` with backstack navigation.

- [ ] **Step 3: Add "Log Meal" button to `MainScreen`**
  Add an M3 Floating Action Button or Button on `MainScreen` that calls `onItemClick(LogMeal)`.

- [ ] **Step 4: Run all unit tests and verify build**
  Run: `.\gradlew.bat test`
  Expected: ALL TESTS PASS.

- [ ] **Step 5: Commit**
  ```powershell
  git add app/src/main/java/com/carburetor/app/Navigation.kt app/src/main/java/com/carburetor/app/ui/main/MainScreen.kt app/src/main/java/com/carburetor/app/feature/meallog/LogMealNavigation.kt
  git commit -m "feat(navigation): wire LogMeal screen into Navigation 3 backstack"
  ```

---

### Task 6: Full Verification & Lint Cleanliness

**Files:**
- Existing repository test and source files

- [ ] **Step 1: Run complete test suite**
  Run: `.\gradlew.bat test`
  Expected: 100% tests passing.

- [ ] **Step 2: Run lint check**
  Run: `.\gradlew.bat lint`
  Expected: Zero errors.

- [ ] **Step 3: Assemble debug build**
  Run: `.\gradlew.bat assembleDebug`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit any cleanup**
  ```powershell
  git commit --allow-empty -m "chore: verify build, test, and lint cleanliness"
  ```

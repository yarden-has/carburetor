# AI Developer Guidelines: Carburetor Android Project

This document establishes the architecture, standards, conventions, and workflows for AI agents and human developers collaborating on the **Carburetor** Android repository.

---

## 1. Project Philosophy & Constraints

- **Domain**: Contextual meal logging and postprandial glucose reference app for Type 1 Diabetics.
- **Offline-First**: All core tracking and querying capabilities must work seamlessly without network connectivity.
- **Scope Discipline**: Implement only the features requested. Do not add speculative abstractions, unrequested domain logic, or unused dependencies.
- **Modern Android**: Leverage current official Android recommendations: Kotlin, Jetpack Compose, Material 3, Navigation 3, and Kotlin Coroutines/Flow.
- **Feature Isolation**: Whenever implementing a new feature, work must be conducted in an isolated Git worktree on a dedicated local branch, never directly on main or in the root repository checkout.


---

## 2. Architecture & Layering

The codebase follows **Clean Architecture** with **Unidirectional Data Flow (UDF)**:

```
┌─────────────────────────────────────────────────────────┐
│                       UI Layer                          │
│  Compose Screens ◄─── StateFlow ◄─── ViewModel          │
│        │                                    ▲           │
│        └── User Events / Actions ───────────┘           │
└───────────────────────────┬─────────────────────────────┘
                            │ Calls
┌───────────────────────────▼─────────────────────────────┐
│                   Domain Layer (Optional)               │
│               Use Cases / Business Logic                │
│                 (Pure Kotlin, No Android)               │
└───────────────────────────┬─────────────────────────────┘
                            │ Calls
┌───────────────────────────▼─────────────────────────────┐
│                      Data Layer                         │
│            Repositories ──► Data Sources                │
│       (Room Database, Preferences, Datastore)           │
└─────────────────────────────────────────────────────────┘
```

### Module & Package Organization
```
com.carburetor.app/
├── CarburetorApplication.kt     # Application entry point
├── MainActivity.kt           # Single activity host
├── Navigation.kt             # Navigation 3 graph and route definitions
├── core/
│   ├── common/               # Result wrappers, DispatcherProvider, utilities
│   ├── database/             # Room DB, DAOs, Entities (when implemented)
│   ├── designsystem/         # Reusable Compose UI components, tokens
│   ├── model/                # Pure Kotlin domain data models
│   └── data/                 # Repositories and data source interfaces
├── feature/                  # Feature packages (e.g., meallog, history, search)
│   └── <feature_name>/
│       ├── <Feature>Screen.kt
│       ├── <Feature>ViewModel.kt
│       ├── <Feature>UiState.kt
│       └── <Feature>Navigation.kt
└── theme/                    # Theme, Color, Type definitions
```

---

## 3. Implementation Conventions for AI Agents

### Jetpack Compose & UI
- **State Hoisting**: Keep composables stateless where possible. Separate the screen container (observing ViewModel) from the presentation composable:
  ```kotlin
  @Composable
  fun FeatureRoute(viewModel: FeatureViewModel = viewModel()) {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      FeatureScreen(uiState = uiState, onAction = viewModel::handleAction)
  }

  @Composable
  fun FeatureScreen(uiState: FeatureUiState, onAction: (FeatureAction) -> Unit) {
      // Presentation only
  }
  ```
- **Previews**: Provide `@Preview` composables for primary UI states (Content, Loading, Error, Empty) covering light and dark themes.
- **Resources**: Do not hardcode user-facing strings or dimensions; use `stringResource(R.string...)` and `dp` units.
- **Edge-to-Edge**: Utilize `safeDrawingPadding()` or system bar insets appropriately.

### State Management & Coroutines
- **UI State**: Model screen state with immutable data classes or sealed interfaces (`@Immutable`).
- **StateFlow Subscription**: Expose UI state using `stateIn`:
  ```kotlin
  val uiState: StateFlow<MyUiState> = repository.getData()
      .asResult()
      .map { toUiState(it) }
      .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(5_000),
          initialValue = MyUiState.Loading
      )
  ```
- **Dispatchers**: Never hardcode `Dispatchers.IO` inside repositories or ViewModels. Inject `DispatcherProvider` for testability.

### Data & Persistence
- Keep domain models pure Kotlin (no Android or Room annotations on core domain models).
- Use mappers between database entities and domain models.
- Expose data streams as `Flow<T>`.

### Internationalization (i18n), Localization & Text Input Handling
- **Full Unicode Support**: All user text inputs (meal location, meal name, description/notes, tags, search bars) must fully support arbitrary non-English UTF-8 Unicode input (Hebrew, Arabic, Japanese, Chinese, Cyrillic, Latin with diacritics/accents like `é`, `ñ`, `ü`). Never impose ASCII-only filters, length constraints based on bytes rather than code points, or restrictive character masks.
- **Bidirectional (RTL/LTR) Layouts & Content Text Direction**:
  - The UI must adapt seamlessly to Right-to-Left (RTL) locales and to RTL user content (e.g., Hebrew or Arabic notes/names) rendered inside an LTR app locale.
  - Use logical properties (`start`/`end` instead of `left`/`right`), test cursor behavior and alignment in text fields, and ensure layout mirroring functions naturally.
  - **Mandatory `TextDirection.Content`**: In Jetpack Compose, `TextDirection.Unspecified` resolves to `LocalLayoutDirection` (`TextDirection.Ltr` in an English UI), which forces RTL text to the left edge and corrupts BiDi ordering of punctuation and numbers. All theme `Typography` styles in `Type.kt` and any `Text` or `OutlinedTextField` rendering user-entered text must use `TextDirection.Content`.
  - **Preserve Typography on `OutlinedTextField`**: Always pass `textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content)` (or `MaterialTheme.typography.<style>.copy(textDirection = TextDirection.Content)`) to `OutlinedTextField` rather than constructing a bare `TextStyle(textDirection = TextDirection.Content)`, which strips font size, line height, and letter spacing.
  - **Mandatory `Modifier.fillMaxWidth()` on Block `Text`**: Any `Text` composable displaying user-entered content (notes, meal name, dropdown item labels) inside a `Column` or block container must include `Modifier.fillMaxWidth()`. Without `fillMaxWidth()`, Compose shrink-wraps the paragraph to `maxIntrinsicWidth` and positions the box on the left side of the parent `Column` (`Alignment.Start` in LTR) even when `TextDirection.Content` is set.
- **Locale-Aware Search & Matching**: Any search or autocomplete mechanism (e.g. fuzzy-searching locations or matching past meal names) must be locale-aware, case-insensitive, and diacritic-insensitive (e.g. using `java.text.Normalizer` or Unicode collation) so users can search effectively in any language.
- **Localized Number Parsing**: For numeric inputs (such as carbohydrate grams), handle localized number inputs and digit formats (including Arabic-Indic numerals) gracefully.
- **Resource Externalization**: Never hardcode user-facing text, button labels, error messages, or placeholders in composables; extract them to `res/values/strings.xml` with translatable formatting.

---

## 4. Testing Standards

- **Unit Tests (`app/src/test`)**:
  - All ViewModels, Use Cases, and Repositories must have corresponding unit tests.
  - Use `runTest` from `kotlinx-coroutines-test`.
  - Assert state transitions using standard JUnit assertions.
- **Compose / Instrumented Tests (`app/src/androidTest`)**:
  - Test critical user interactions and UI components using `androidx.compose.ui.test`.
  - Verify screen behavior across different states (e.g. error banner display, button click triggers).

---

## 5. Dependency Management

- All dependencies and versions are managed centrally in `gradle/libs.versions.toml`.
- When adding new dependencies:
  1. Add the version in `[versions]`.
  2. Declare the library in `[libraries]`.
  3. Reference via `alias(libs.xxx)` in `app/build.gradle.kts`.
- Do not introduce redundant or duplicate libraries.

---

## 6. Build & Verification Commands

```powershell
# Run unit tests
.\gradlew.bat test

# Run lint checks
.\gradlew.bat lint

# Build debug APK
.\gradlew.bat assembleDebug

# Check dependency updates
.\gradlew.bat dependencyUpdates
```

---

## 7. Guidelines for AI Changes

1. **Verify Before Completion**: Always run `.\gradlew.bat test` to confirm changes compile and pass before declaring tasks complete.
2. **Follow Existing Style**: Adhere to existing patterns, indentation, and structure.
3. **No Unrequested Logic**: Do not speculate on future features; build only the requested increment.
4. **Internationalization & Input Handling**: Ensure all screens and components support arbitrary non-English languages, Unicode text inputs, RTL/LTR layouts, `TextDirection.Content` + `Modifier.fillMaxWidth()` on user-content `Text` composables, and locale-aware search without ASCII-only assumptions.
5. **Feature Workspaces & Git Branches**: When implementing any new feature, always create a local Git branch with an appropriate name and work inside an isolated Git worktree (see Section 8). Never implement new feature work directly on the root workspace checkout or on main.

---

## 8. Feature Development Workflow (Mandatory Git Branch & Worktree)

Whenever asked to implement a new feature in this project:

1. **Local Branch Creation**:
   - Create a dedicated local Git branch with an appropriate, descriptive name following standard naming conventions (e.g., `feature/<feature-name>` or `feat/<feature-name>`).
   - Do NOT implement new features directly on `main`.

2. **Git Worktree Isolation**:
   - Always create and switch into an isolated Git worktree for the feature before writing or editing code.
   - Use the `.worktrees/` directory (which is ignored by `.gitignore`):
     ```powershell
     git worktree add .worktrees/<branch-name> -b <branch-name>
     ```
   - Perform all development, file modifications, builds, and test executions inside that worktree directory.
   - Follow the `using-git-worktrees` skill procedure when setting up the workspace.

3. **Baseline & Verification**:
   - Verify a clean baseline (`.\gradlew.bat test`) in the worktree before making changes.
   - Run tests and lint before completing the feature.


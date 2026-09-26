# Refactor Project to "Carburetor" Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor the entire project name and package structure from "carbing" to "carburetor" across Gradle build files, Android manifests, Kotlin source files, tests, and documentation, then verify and push the changes to git.

**Architecture:** Clean Architecture Android project refactor updating project settings, application ID, namespace, package directories from `com.carbing.app` to `com.carburetor.app`, class and theme names, resource values, documentation, followed by validation through test execution and APK assembly.

**Tech Stack:** Android, Kotlin, Jetpack Compose, Gradle Kotlin DSL, Git.

**Spec:** Direct user request: "This project is currently named 'carbing'. Refactor it to 'carburetor' everywhere necessary (code, docs, settings and so on) and push all of the changes to git"

## Global Constraints

- Refactor all references from "carbing" / "Carbing" to "carburetor" / "Carburetor".
- Package identifier must be `com.carburetor.app`.
- Root project name must be `Carburetor`.
- Application class must be `CarburetorApplication`.
- Theme must be `CarburetorTheme` and `Theme.Carburetor`.
- App display name string must be `Carburetor`.
- All tests must pass via `.\gradlew.bat test`.
- Debug build must compile via `.\gradlew.bat assembleDebug`.
- All changes must be committed and pushed to git remote `origin main`.

## Review Focus

1. Package declaration and directory matching: every Kotlin file in `src/main`, `src/test`, and `src/androidTest` must match `com.carburetor.app` path structure.
2. Manifest references: `android:name` in `AndroidManifest.xml` must point to `.CarburetorApplication` and theme must match `@style/Theme.Carburetor`.
3. Resource files: `strings.xml` and `themes.xml` must define the updated app name and style.
4. Compose Theme naming: `CarbingTheme` callers in `MainActivity.kt` and `MainScreen.kt` must match `CarburetorTheme` in `Theme.kt`.
5. Remaining references: `git grep -i "carbing"` should return 0 occurrences in project code and documentation (except if git history or origin URL contains repo name).

---

### Task 1: Gradle Build Configuration and Android Resources

**Files:**
- Modify: `settings.gradle.kts`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values/themes.xml`
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: Project root name `"Carburetor"`, namespace `"com.carburetor.app"`, app name string `"Carburetor"`, theme style `"Theme.Carburetor"`, manifest referencing `.CarburetorApplication`.

- [ ] **Step 1: Update `settings.gradle.kts` rootProject.name**
  Change `rootProject.name = "Carbing"` to `rootProject.name = "Carburetor"`.

- [ ] **Step 2: Update `app/build.gradle.kts` namespace and applicationId**
  Change `namespace = "com.carbing.app"` to `"com.carburetor.app"`.
  Change `applicationId = "com.carbing.app"` to `"com.carburetor.app"`.

- [ ] **Step 3: Update `app/src/main/res/values/strings.xml` and `themes.xml`**
  Change `app_name` to `"Carburetor"`.
  Change `style name="Theme.Carbing"` to `style name="Theme.Carburetor"`.

- [ ] **Step 4: Update `app/src/main/AndroidManifest.xml`**
  Change `android:name=".CarbingApplication"` to `android:name=".CarburetorApplication"`.
  Change `android:theme="@style/Theme.Carbing"` to `android:theme="@style/Theme.Carburetor"`.

---

### Task 2: Refactor Kotlin Packages, Classes, and Themes

**Files:**
- Move: `app/src/main/java/com/carbing/app/` -> `app/src/main/java/com/carburetor/app/`
- Rename: `app/src/main/java/com/carburetor/app/CarbingApplication.kt` -> `CarburetorApplication.kt`
- Move: `app/src/test/java/com/carbing/app/` -> `app/src/test/java/com/carburetor/app/`
- Move: `app/src/androidTest/java/com/carbing/app/` -> `app/src/androidTest/java/com/carburetor/app/`
- Modify: all Kotlin source files to update package `com.carburetor.app`, imports, `CarburetorTheme`, and `CarburetorApplication`.

**Interfaces:**
- Consumes: namespace `"com.carburetor.app"` and style `"Theme.Carburetor"`.
- Produces: Kotlin sources with `package com.carburetor.app...`, `CarburetorApplication`, `CarburetorTheme`.

- [ ] **Step 1: Relocate directory structure from `com/carbing/app` to `com/carburetor/app`**
  Move all directories in `main`, `test`, and `androidTest`.
  Rename `CarbingApplication.kt` to `CarburetorApplication.kt`.

- [ ] **Step 2: Update `CarburetorApplication.kt`**
  Update package to `com.carburetor.app`.
  Rename class `CarbingApplication` to `CarburetorApplication`.
  Update KDoc comment from `Carbing Android app` to `Carburetor Android app`.

- [ ] **Step 3: Update theme and UI files**
  In `theme/Theme.kt`: update package `com.carburetor.app.theme`, rename function `CarbingTheme` to `CarburetorTheme`.
  In `theme/Color.kt`, `theme/Type.kt`: update package to `com.carburetor.app.theme`.
  In `MainActivity.kt`: update package to `com.carburetor.app`, import `CarburetorTheme`, call `CarburetorTheme`.
  In `ui/main/MainScreen.kt`: update package `com.carburetor.app.ui.main`, imports, and `CarburetorTheme` in Previews.
  In `ui/main/MainScreenViewModel.kt`: update package `com.carburetor.app.ui.main` and imports.

- [ ] **Step 4: Update core, data, navigation, and test files**
  In `Navigation.kt`, `NavigationKeys.kt`: update package `com.carburetor.app` and imports.
  In `core/common/Result.kt`, `core/common/DispatcherProvider.kt`: update package `com.carburetor.app.core.common`.
  In `data/DataRepository.kt`: update package `com.carburetor.app.data`.
  In `test/.../ResultTest.kt`, `test/.../MainScreenViewModelTest.kt`: update package `com.carburetor.app...` and imports.
  In `androidTest/.../MainScreenTest.kt`: update package `com.carburetor.app.ui.main` and KDoc.

---

### Task 3: Update Project Documentation

**Files:**
- Modify: `README.md`
- Modify: `AGENTS.md`

- [ ] **Step 1: Update `README.md`**
  Replace `# carbing` with `# carburetor`.
  Replace all occurrences of `carbing` with `carburetor` across descriptions and introductory text.

- [ ] **Step 2: Update `AGENTS.md`**
  Update title to `# AI Developer Guidelines: Carburetor Android Project`.
  Update repository references from `Carbing` to `Carburetor`.
  Update package tree diagrams from `com.carbing.app/` and `CarbingApplication.kt` to `com.carburetor.app/` and `CarburetorApplication.kt`.

---

### Task 4: Verification (Compile, Test, Residual Check)

**Files:**
- Verification only

- [ ] **Step 1: Check for any remaining occurrences of "carbing" in codebase**
  Run: `git grep -i "carbing"`
  Expected: No occurrences in tracked project files (except possibly git remote URL).

- [ ] **Step 2: Run unit tests**
  Run: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat test`
  Expected: BUILD SUCCESSFUL with all tests passing.

- [ ] **Step 3: Run assembleDebug**
  Run: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat assembleDebug`
  Expected: BUILD SUCCESSFUL, generating debug APK.

---

### Task 5: Git Commit and Push

**Files:**
- Staged changes

- [ ] **Step 1: Review git status and diff**
  Run: `git status`

- [ ] **Step 2: Stage and commit all changes**
  Run: `git add -A`
  Run: `git commit -m "refactor: rename project from carbing to carburetor"`

- [ ] **Step 3: Push changes to git remote**
  Run: `git push origin main`
  Expected: Successfully pushed to `origin/main`.

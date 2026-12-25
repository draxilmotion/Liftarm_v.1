# Implementation Plan - Modern Architecture Migration

This plan outlines the refactoring of My Application to follow modern Android development standards, including Clean Architecture principles and Dependency Injection with Hilt.

## User Review Required

> [!WARNING]
> **Breaking Changes**: This refactor involves moving almost every file in the project and changing how ViewModels are instantiated. While the UI functionality will remain the same, the codebase will look significantly different.

## Proposed Changes

### 1. Build Infrastructure
- **Hilt Integration**: Add Hilt dependencies (`com.google.dagger:hilt-android`) and KSP support to `build.gradle.kts` and `libs.versions.toml`.

### 2. Dependency Injection (DI)
- **Hilt Application**: Annotate `MyApplication` with `@HiltAndroidApp`.
- **Database Module**: Create `DatabaseModule.kt` to provide `AppDatabase` and `ProjectDao`.
- **Network Module**: Create `NetworkModule.kt` to provide `Retrofit` and `RebrickableApiService`.
- **Repository Module**: Create `RepositoryModule.kt` to provide `ProjectRepository`.

### 3. Data Layer Refactoring
- Move all Room-related files to `com.example.myapplication.data.local`.
- Move Retrofit and API models to `com.example.myapplication.data.remote`.
- Move `ProjectRepository` to `com.example.myapplication.data.repository`.

### 4. UI & ViewModel Refactoring
- Move existing ViewModels to use constructor injection with `@Inject`.
- Update ViewModels to extend `ViewModel()` instead of `AndroidViewModel(application)` where possible, injecting `Context` or `Application` only when strictly necessary via `@ApplicationContext`.
- Reorganize screens and viewmodels into feature-based subpackages under `com.example.myapplication.ui.feature`.
- Replace `viewModel()` with `hiltViewModel()` in Composable screens.

### 5. Project Cleanup
- Move `.artifact.md` files from source directories to the root or designated artifacts folder.
- Organize utility classes into `com.example.myapplication.util`.

## Verification Plan

### Automated Tests
- **Build Verification**: Run `./gradlew assembleDebug` to ensure all Hilt-generated code is correct and there are no circular dependencies.
- **Unit Tests**: Verify that existing logic in ViewModels remains intact after refactoring.

### Manual Verification
- **App Launch**: Verify the app starts correctly and the Splash screen transitions to Home.
- **Feature Check**: Test key features like Set Search, Collection sync, and Project management to ensure repositories and services are correctly injected.
- **DI Profiling**: Check Logcat for any Hilt-related initialization errors.

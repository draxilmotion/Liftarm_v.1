# Architecture Analysis Results

## Current Architecture
The application currently follows a basic **MVVM (Model-View-ViewModel)** pattern but lacks formal Dependency Injection and has a highly centralized UI layer.

### Key Observations:
- **Dependency Injection**: None. ViewModels are instantiated using the default `viewModel()` delegate, and dependencies (like `ProjectRepository` and `RebrickableApiService`) are created manually inside ViewModels or passed via the `Application` context.
- **Package Structure**: Flat and cluttered. Most UI-related code (Screens and ViewModels) resides in `com.example.myapplication.ui`. Data layer components are somewhat grouped in `com.example.myapplication.data`.
- **Navigation**: Managed by a large `NavHost` inside `SetSearchScreen.kt`, making it difficult to maintain as the app grows.
- **Data Layer**: Room database and Retrofit service are initialized using manual singletons or lazy properties.

## Target Architecture (Clean Architecture + Hilt)
The goal is to migrate towards a more modular, testable, and scalable architecture using modern Android best practices.

### Proposed Stack:
- **DI**: Hilt (Standard for Android).
- **Network**: Retrofit (Keep current, move to Hilt module).
- **Database**: Room (Keep current, move to Hilt module).
- **UI**: Jetpack Compose (Keep current, improve package organization).
- **Navigation**: Centralized Compose Navigation with Hilt integration.

### Proposed Package Structure:
```
com.example.myapplication
├── data
│   ├── local          (DAOs, Entities, Database)
│   ├── remote         (API Services, DTOs)
│   └── repository     (Repository Implementations)
├── di                 (Hilt Modules)
├── domain             (Use Cases, Models - if needed)
├── ui
│   ├── common         (Reusable Composables)
│   ├── theme          (Theme, Color, Type)
│   └── feature        (Feature-based packages: splash, home, search, etc.)
│       └── [feature_name]
│           ├── [Feature]Screen.kt
│           └── [Feature]ViewModel.kt
└── util               (Helpers, Extensions)
```

## Action Plan:
1. **Infrastructure**: Add Hilt dependencies and plugin.
2. **DI Setup**: Create Hilt modules for Network, Database, and Repository.
3. **Refactor Data Layer**: Move files to the new package structure.
4. **Refactor ViewModels**: Inject dependencies via constructor using `@HiltViewModel`.
5. **Refactor UI**: Move screens to feature-based packages and use `hiltViewModel()`.
6. **Cleanup**: Remove unused files and non-code artifacts from source directories.

# Implementation Plan - Fix Navigation Crash (Destination "home" not found)

The application crashes with a `java.lang.IllegalArgumentException: Navigation destination that matches route home cannot be found` during the transition from the Splash screen.

## Analysis

In [SetSearchScreen.kt](file:///C:/Users/ivans/AndroidStudioProjects/MyApplication2/app/src/main/java/com/example/myapplication/ui/SetSearchScreen.kt), the `NavHost` padding depends on the `currentRoute`:

```kotlin
val topPadding = if (showMainHeader && currentRoute != "splash") paddingValues.calculateTopPadding() else 0.dp

NavHost(
    navController = navController,
    startDestination = "splash",
    modifier = Modifier.padding(top = topPadding, ...)
) { ... }
```

When navigating from `"splash"` to `"home"`:
1. `navController.navigate("home")` is called.
2. The backstack updates, and `currentRoute` changes to `"home"`.
3. `topPadding` recalculates to a non-zero value.
4. `SetSearchScreen` recomposes, passing a **new Modifier** to the `NavHost`.
5. The `NavHost` recomposes. If this happens while the navigation engine is still resolving the transition, it can lose track of the destinations in the graph, resulting in the reported crash.

The existing "Bug Fix" code in `SetSearchScreen.kt` attempts to catch this and retry, but the fact that it's hitting the `catch` block at all indicates the graph is unstable.

## Proposed Changes

### [Component: UI Navigation]

#### [MODIFY] [SetSearchScreen.kt](file:///C:/Users/ivans/AndroidStudioProjects/MyApplication2/app/src/main/java/com/example/myapplication/ui/SetSearchScreen.kt)

1.  **Stabilize NavHost Modifier**: Remove the dynamic `topPadding` from the `NavHost` modifier to prevent it from triggering a structural recomposition of the navigation container during route changes.
2.  **Internal Padding Application**: Apply the required padding *inside* the destinations that need it. This keeps the `NavHost` shell stable.
3.  **Clean up Navigation Logic**: Simplify the navigation callback in `SplashScreen` now that the graph will be stable.

## Verification Plan

### Manual Verification
1.  Launch the app and verify the splash screen shows correctly (full screen, no top bar padding).
2.  Wait for the 4-second timeout.
3.  Confirm it navigates to the Home screen without crashing.
4.  Verify that the Home screen (and subsequent screens) correctly display the top bar and have the appropriate padding.

### Automated Tests
- Build the project to ensure no syntax errors were introduced during the refactor.

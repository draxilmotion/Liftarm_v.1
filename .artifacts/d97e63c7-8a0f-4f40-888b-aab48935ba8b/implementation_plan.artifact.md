# Implementation Plan - Fix Navigation Crash

The application crashes with a `java.lang.IllegalArgumentException` when navigating from the Splash screen to the Home screen. The error indicates that the route `"home"` cannot be found in the navigation graph.

## Problem Analysis

The error message:
`java.lang.IllegalArgumentException: Navigation destination that matches route home cannot be found in the navigation graph ComposeNavGraph(0x0) startDestination={Destination(0xb6b16c34) route=splash}`

This suggests that at the moment `navController.navigate("home")` is called, the navigation graph attached to the `navController` only contains the `"splash"` destination.

In [SetSearchScreen.kt](file:///C:/Users/ivans/AndroidStudioProjects/MyApplication2/app/src/main/java/com/example/myapplication/ui/SetSearchScreen.kt), the `NavHost` is defined within a `Scaffold`'s content lambda. The `NavHost`'s `modifier` includes a `topPadding` that depends on `currentRoute`.

```kotlin
val currentRoute = currentDestination?.route
// ...
val topPadding = if (showMainHeader && currentRoute != "splash") paddingValues.calculateTopPadding() else 0.dp
NavHost(
    navController = navController,
    modifier = Modifier.padding(top = topPadding, ...),
    // ...
) {
    composable("splash") { ... }
    composable("home") { ... }
    // ...
}
```

When `navigate("home")` is called:
1. The backstack updates.
2. `currentRoute` changes from `"splash"` to `"home"`.
3. This triggers a recomposition of `SetSearchScreen`.
4. `topPadding` is recalculated (it was `0.dp`, now it's `paddingValues.calculateTopPadding()`).
5. The `NavHost` is recomposed with a new `modifier`.

This rapid recomposition during the transition might be causing the `NavController` to temporarily lose its graph or for the graph to be in an inconsistent state during the `navigate` call, especially if `navigate` is called from a callback like `onTimeout` which might be capturing an older state.

## Proposed Changes

### 1. Stabilize NavHost Graph
We will move the navigation graph definition into a `remember` block or separate the `NavHost` from the padding-dependent logic to prevent unnecessary graph rebuilds during navigation.

### 2. Safer Navigation from Splash
Instead of calling `navController.navigate("home")` directly from a callback, we will use a `LaunchedEffect` that reacts to a "finished" state from the `SplashScreen`, ensuring navigation happens in a controlled manner within the Compose lifecycle.

### 3. [MODIFY] [SetSearchScreen.kt](file:///C:/Users/ivans/AndroidStudioProjects/MyApplication2/app/src/main/java/com/example/myapplication/ui/SetSearchScreen.kt)
- Refactor the `NavHost` to ensure the graph is stable.
- Update the `SplashScreen` transition logic.

## Verification Plan

### Manual Verification
- Run the application.
- Observe the Splash screen (4 seconds).
- Verify the app successfully transitions to the Home screen without crashing.
- Test navigating through the drawer to ensure other routes still work correctly.

### Automated Tests
- Since this is a navigation state issue, manual verification on a device/emulator is the most reliable way to confirm the fix.

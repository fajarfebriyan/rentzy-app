# Compose Conventions

Conventions for Compose Multiplatform UI in Rentzy.

## Component Types & Suffixes

| Type | Naming | Example | Location |
|------|--------|---------|----------|
| **Screen** | `<Feature>Screen` | `HomeScreen`, `PropertyListScreen` | `presentation/` |
| **ViewModel** | `<Feature>ViewModel` | `HomeViewModel` | `presentation/` |
| **State** | `<Feature>State` | `HomeState` | `presentation/` |
| **Reusable component** | plain descriptive name | `StatCard`, `AddPropertyDialog` | `presentation/` (feature-local) |
| **Design-system component** | `Rentzy<Name>` | `RentzyButton`, `RentzyTextField`, `RentzyEmptyState`, `RentzyLoading` | `:libraries:design` |

## Screen Pattern

Screens are **plain `@Composable` functions** (not objects). They obtain the ViewModel via `koinViewModel()` and observe state with `collectAsStateWithLifecycle()`. Navigation is passed in as lambda parameters so features stay decoupled from the nav graph.

```kotlin
@Composable
fun PropertyListScreen(
    modifier: Modifier = Modifier,
    onOpenProperty: (Long) -> Unit = {},
    viewModel: PropertyListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // ... render based on state
}
```

Rules:
- Get the ViewModel via `koinViewModel()` (import `org.koin.compose.viewmodel.koinViewModel`) — never construct it manually.
- Inject other singletons (e.g. `SettingsStore`) via `koinInject()` (`org.koin.compose.koinInject`).
- Observe with `collectAsStateWithLifecycle()` (import `androidx.lifecycle.compose.collectAsStateWithLifecycle`) — not `collectAsState()`.

## Rendering `Resource<T>`

Exhaustive `when` over the resource; use the shared state views for loading/empty/error:

```kotlin
when (val summary = state.summary) {
    Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
    Resource.Empty -> RentzyEmptyState("Nothing here yet")
    is Resource.Error -> RentzyEmptyState("Couldn't load", summary.throwable.message)
    is Resource.Success -> Content(summary.data)
}
```

## State Hoisting

Components receive **data + callbacks**, never ViewModels. Local UI-only state (e.g. text fields in a dialog) uses `remember { mutableStateOf(...) }`; anything that must survive/observe goes through the ViewModel state.

## Navigation

- Top-level destinations: the `RentzyDestination` enum in `:app:shared`.
- `RentzyApp` hosts the single `NavHost` + bottom `NavigationBar`.
- To add a top-level tab: add an enum entry and a `composable(route) { ... }` in `RentzyApp`.
- For drill-down, pass an `onOpenX: (id) -> Unit` lambda into the screen and wire `navController.navigate(...)` in `RentzyApp`.

## Theming

- Wrap everything in `RentzyTheme { }` (from `:libraries:design`). It defines light/dark Material3 color schemes.
- Do not hardcode hex colors in features — use `MaterialTheme.colorScheme` / the design library.
- Use `MaterialTheme.typography` for text styles.

## Internationalization (required)

- **No hardcoded user-facing strings.** The app ships **EN + ID**.
- Route text through Compose Multiplatform resources (`commonMain/composeResources/values/strings.*`) — add string tables as features are built.
- Format money with `formatCurrency(amount, currencyCode)` from `:libraries:ktutil` (locale-aware per platform); the active currency comes from `SettingsStore.currencyCode`.

## Platform-Specific Composables

If a composable must differ per platform, use the `expect`/`actual` file convention (`Foo.kt` / `Foo.android.kt` / `Foo.ios.kt`). Most UI is fully shared in `commonMain`.

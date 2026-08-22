# Naming Conventions

All patterns reflect the actual Rentzy codebase.

## Package Naming

Base package: `com.rentzy`

| Module Type | Package Pattern | Example |
|-------------|----------------|---------|
| Feature API | `com.rentzy.<feature>_api` | `com.rentzy.property_api` |
| Feature Impl | `com.rentzy.<feature>_impl` | `com.rentzy.property_impl` |
| Library | `com.rentzy.<library>` | `com.rentzy.database`, `com.rentzy.design` |
| App (shared) | `com.rentzy.shared` | `com.rentzy.shared.navigation` |
| App (android) | `com.rentzy` | `com.rentzy` (Application, MainActivity) |

> Feature packages use **underscore** (`property_impl`) while Gradle module paths use a **hyphen** (`:features:property:property-impl`).

### Sub-packages within a feature-impl
```
com.rentzy.<feature>_impl.data/          # Repository, DataMapper
com.rentzy.<feature>_impl.domain/        # UseCase implementations
com.rentzy.<feature>_impl.presentation/  # Screen + ViewModel + State + components
com.rentzy.<feature>_impl.di/            # Koin module
```

### Feature-api
```
com.rentzy.<feature>_api.model/          # Domain data classes
```

## File Naming

| Type | Pattern | Example |
|------|---------|---------|
| ViewModel | `<Feature>ViewModel.kt` | `HomeViewModel.kt`, `PropertyListViewModel.kt` |
| State | `<Feature>State.kt` | `HomeState.kt`, `PropertyListState.kt` |
| Screen | `<Feature>Screen.kt` | `HomeScreen.kt`, `PropertyListScreen.kt` |
| UseCase | `<Action>UseCase.kt` (or grouped `<Feature>UseCases.kt`) | `GetDashboardSummaryUseCase.kt`, `PropertyUseCases.kt` |
| Repository | `<Feature>Repository.kt` | `HomeRepository.kt`, `PropertyRepository.kt` |
| DataMapper | `<Feature>Mapper.kt` | `PropertyMapper.kt` |
| Domain model | `<Model>.kt` | `Property.kt`, `DashboardSummary.kt` |
| Room entity | `<Name>Entity.kt` | `PropertyEntity.kt`, `LeaseEntity.kt` |
| Room DAO | `<Name>Dao.kt` | `PropertyDao.kt`, `BillDao.kt` |
| DI module | `<Feature>Module.kt` | `HomeModule.kt`, `DatabaseModule.kt` |
| Design component | `Rentzy<Name>.kt` | `RentzyButton.kt`, `RentzyTextField.kt` |
| Extension | `<Type>Ext.kt` | `StringExt.kt` |
| Formatter/util | `<Name>Formatter.kt` / `<Name>Util.kt` | `MoneyFormatter.kt` |

### `expect`/`actual` file naming
```
commonMain:  FileName.kt
androidMain: FileName.android.kt
iosMain:     FileName.ios.kt
```

## Class & Interface Naming

| Type | Convention | Example |
|------|-----------|---------|
| Interface | Descriptive noun, no `I` prefix | `Sharer`, `Notifier`, `ReportExporter`, `CoroutineDispatchers` |
| Implementation | Platform/impl prefix or `Impl` suffix | `AndroidSharer`, `IosSharer`, `DefaultCoroutineDispatchers` |
| Sealed class | Descriptive noun | `Resource<T>` |
| Domain model | Business noun | `Property`, `RentalUnit`, `DashboardSummary` |
| Room entity | Noun + `Entity` | `PropertyEntity`, `PaymentEntity` |
| Room DAO | Noun + `Dao` | `PropertyDao` |
| Enum (shared domain) | Business noun | `BillingPeriod`, `UnitStatus`, `BillStatus` |

> **Kotlin `Unit` clash**: the rentable-space domain model is `RentalUnit` (entity `UnitEntity`, table `units`) to avoid colliding with `kotlin.Unit`.

## Koin Module Variable Naming

Top-level `val`s, camelCase, suffixed `Module`:
```kotlin
val baseClassModule = module { ... }
val databaseModule = module { ... }
val homeModule = module { ... }
val propertyModule = module { ... }
// platform-specific:
expect val platformDatabaseModule: Module
expect val platformLocalStorageModule: Module
expect val platformModule: Module
```

## Constants

- `const val` in `companion object` or top-level `object`, `UPPER_SNAKE_CASE`.

## Android Namespace

Each module's `android { }` block (inside `kotlin { }`, new KMP-library plugin) sets a unique namespace:
```kotlin
android { namespace = "com.rentzy.<module>" }  // e.g. "com.rentzy.property_impl"
```

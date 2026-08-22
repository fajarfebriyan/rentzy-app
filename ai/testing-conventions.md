# Testing Conventions

> Test infrastructure is still evolving. This documents the conventions to follow when adding tests.

## Frameworks

| Framework | Purpose | Catalog alias |
|-----------|---------|---------------|
| `kotlin-test` | Assertions (`assertEquals`, `assertTrue`, ...) | `libs.kotlin.test` |
| `kotlinx-coroutines-test` | `runTest`, `TestDispatcher` | `libs.kotlinx.coroutines.test` |

Add them to `commonTest.dependencies` (already wired in the library and feature modules that need tests).

## Test Location

```
src/commonTest/kotlin/    # Shared tests — preferred (run on all targets)
```
Run with `./gradlew test` (host) or the target-specific tasks, e.g.
`./gradlew :features:property:property-impl:iosSimulatorArm64Test`.

## What to Test

| Layer | What to test | Priority |
|-------|-------------|----------|
| **UseCase** | Business logic, delegation, error propagation | High |
| **Repository / DataMapper** | Entity ⇄ domain mapping correctness | High |
| **ViewModel** | State transitions (`Loading` → `Success` / `Error`) | Medium |
| **Room DAO** | Query/aggregate correctness (in-memory DB) | Medium |
| **Compose UI** | Renders and handles interactions | Low |

## AAA Structure

```kotlin
@Test
fun `maps PropertyEntity to Property`() {
    // Arrange
    val mapper = PropertyMapper()
    val entity = PropertyEntity(id = 1, name = "Kos Mawar", address = "Jl. Melati 3")

    // Act
    val result = mapper.toDomain(entity)

    // Assert
    assertEquals(1, result.id)
    assertEquals("Kos Mawar", result.name)
}
```

## ViewModel Testing

Provide a test `CoroutineDispatchers` backed by a `TestDispatcher`, and run inside `runTest`:

```kotlin
class FakeDispatchers(d: CoroutineDispatcher) : CoroutineDispatchers {
    override val main = d; override val io = d; override val default = d; override val unconfined = d
}

@Test
fun `refresh sets Loading then Success`() = runTest {
    val vm = HomeViewModel(FakeDispatchers(UnconfinedTestDispatcher()), FakeGetDashboardSummary())
    advanceUntilIdle()
    assertTrue(vm.state.value.summary is Resource.Success)
}
```

## Fakes vs Mocks

**Prefer fakes** (hand-written implementations) over mocking libraries — they are explicit and fully KMP-compatible. Keep them in a `fake/` sub-package next to the tests.

```kotlin
class FakePropertyRepository(private val stored: MutableList<Property> = mutableListOf()) {
    fun observeProperties(): Flow<List<Property>> = flowOf(stored)
    suspend fun saveProperty(p: Property): Long { stored += p; return p.id }
}
```

## Test Naming

Backtick-quoted, descriptive:
```kotlin
@Test fun `given blank name, addProperty does nothing`() = runTest { ... }
@Test fun `observeProperties emits Empty when table is empty`() = runTest { ... }
```

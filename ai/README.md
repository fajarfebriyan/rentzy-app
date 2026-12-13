## AI / Agent docs (canonical)

This directory is the **canonical home** for all AI-agent guidance for this repo, shared across:

- Claude (Claude Code / chat-based)
- Cursor
- Android Studio / IntelliJ users (human + AI assistants)
- Other IDE agents

If you're looking for "how to work in this repo", start here.

### Docs

| File | What it covers |
|------|---------------|
| [`spec.md`](./spec.md) | **Main spec** — product context (offline-first landlord app), tech stack (Kotlin 2.3.21, Compose Multiplatform, Room KMP, Koin, Navigation Compose), repo structure, build commands, guardrails, definition of done |
| [`architecture.md`](./architecture.md) | Module dependency graph, layer responsibilities (Presentation/Domain/Data), source-set structure (`commonMain`/`androidMain`/`iosMain`), the complete `expect`/`actual` table, Navigation + Koin assembly, data-flow diagram |
| [`code-patterns.md`](./code-patterns.md) | Real code templates: BaseViewModel + State with `Resource<T>`, BaseUseCase, Repository, DataMapper, Room DAO/entity, Koin module, `expect`/`actual`, full feature package layout |
| [`compose-conventions.md`](./compose-conventions.md) | Screen/component patterns, `koinViewModel()` + `collectAsStateWithLifecycle`, loading/error handling, design-system components, platform-specific composables |
| [`naming-conventions.md`](./naming-conventions.md) | Package naming (`com.rentzy.<feature>_impl`), file naming per layer, `expect`/`actual` file suffixes, class/interface naming, Koin variable naming, Android namespace rules |
| [`testing-conventions.md`](./testing-conventions.md) | Frameworks, what to test per layer, AAA structure, ViewModel/UseCase/Mapper testing, fakes over mocks |

### Tool-specific integration
Config files live in tool-specific paths but stay **minimal** and point back to this `ai/` directory to avoid drift.

- **Claude**: `CLAUDE.md` at repo root (entrypoint that links here)
- **Generic**: `AGENTS.md` at repo root (entrypoint that links here)

### Repo guardrails (high priority)
- **Offline-first, no backend.** There is **no networking layer and no authentication**. Do not add Ktor/HTTP, login, or cloud sync without explicit approval — it contradicts the product's core principle. Approved exception: `libraries/ads` loads ads (AdMob, Android); user data never leaves the device.
- **Do not commit secrets** (keystores, `local.properties`, signing configs, tokens).
- **Do not change dependency/toolchain versions** (Kotlin/AGP/Gradle/`libs.versions.toml`) unless explicitly requested. The toolchain is version-sensitive — see `spec.md`.
- **Do not add new Gradle plugins** without explicit approval.
- **Feature `-impl` must never depend on another feature's `-impl`** — communicate through `-api` models/interfaces bound in Koin.
- **Both targets must compile** — every change must work on `androidMain` and `iosMain`. Platform-specific code uses `expect`/`actual`.
- **Zero hardcoded user-facing strings** — the app is bilingual (EN/ID). Route UI text through resources (see `compose-conventions.md`).

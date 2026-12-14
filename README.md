# Market Insights & Execution — Compose Multiplatform

A live, high-frequency market screen (bond yields + equities), analyst research calls and a
pre-trade-validated order ticket, built with **Kotlin Multiplatform + Compose Multiplatform**
for **Android, iOS and Desktop**.

📄 [ADR-001 — Architecture](docs/ADR-001-market-insights-architecture.md) ·
🧑‍🏫 [Code review (mentoring)](docs/CODE_REVIEW.md) ·
🌿 [Commit plan](docs/COMMIT_PLAN.md)

## Modules
```
build-logic/             convention plugin: one definition of a "KMP library"
gradle/libs.versions.toml  version catalog (single source of truth)
core/model               immutable domain types, fixed-point Price
core/domain              TradeValidator — pure business rules (+ tests)
core/data                mock feed, conflating repository, research repo (+ tests)
core/designsystem        theme, PriceTicker (custom Layout), draw-phase TickFlash
feature/market-insights  ViewModel (split state streams), screen (+ tests)
composeApp               Android / Desktop / iOS entry points, Swift facade (TradeApi)
iosApp/                  SwiftUI host, native SwiftUI interop example, SPM manifest
```

## Performance highlights
| Problem | Technique | Where |
|---|---|---|
| Feed ticks faster than the display refreshes | `scan` into PersistentMap → `sample(50ms)` → `flowOn(Default)` | `MarketFeedRepository.kt` |
| A tick re-renders the whole screen | State object passed down, read per LazyColumn item; stable keys | `MarketInsightsScreen.kt` |
| Flash animation recomposes rows | Animated value read only in `drawBehind` (draw phase) | `TickFlash.kt` |
| Column jitter as digits change width | Custom `Layout`, tabular figures, monotonic width | `PriceTicker.kt` |
| Cross-module models treated as unstable | `compose_stability.conf` + compiler reports | root, feature gradle |
| Floating-point pricing errors | `Price` value class in 1/10,000 fixed-point | `Price.kt` |

## Run
```bash
gradle wrapper --gradle-version 8.11.1   # first time only, then commit the wrapper
./gradlew :composeApp:run                # Desktop
./gradlew :composeApp:installDebug       # Android
./gradlew allTests                       # all unit tests on all targets
./gradlew :composeApp:assembleSharedXCFramework   # iOS XCFramework for SPM
```
**iOS:** create the Xcode project with the Kotlin Multiplatform wizard (or Android Studio's KMP plugin)
and add `iosApp/iosApp/*.swift`; the framework is linked through the standard
`embedAndSignAppleFrameworkForXcode` build phase.

<img width="1920" height="1080" alt="image" src="https://github.com/user-attachments/assets/805584f5-ddb2-4732-ab31-187e7101a7c4" />


## Swift interop
`TradeApi` is a small, Swift-friendly facade: Strings for prices at the boundary (no Double
drift), sealed results as exhaustive Swift enums and Flows as `AsyncSequence` (via SKIE).
See `iosApp/iosApp/OrderTicketModel.swift`.

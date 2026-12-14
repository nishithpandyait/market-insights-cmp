# ADR-001: Architecture for the "Market Insights & Execution" module

**Status:** Proposed · **Audience:** Product, UX, Backend Architecture · **Scope:** Android, iOS, Desktop

## Context
The module shows a live feed of bond yields and equity prices that can tick hundreds of times per second, alongside analyst research calls and an order ticket. Three requirements drive every decision: **precision** (no rounding errors on money), **smoothness** (no UI stutter at any feed rate), and **consistency** (identical behaviour and validation rules on every platform).

## Decision
**Kotlin Multiplatform with Compose Multiplatform UI, Clean Architecture layers, and MVVM with unidirectional data flow.**

| Layer | Module | Shared? | Responsibility |
|---|---|---|---|
| Model | `core:model` | 100% | Immutable domain types; fixed-point `Price` (no floating point) |
| Domain | `core:domain` | 100% | Pure business rules, e.g. `TradeValidator` (pre-trade checks) |
| Data | `core:data` | 100% | Repositories; feed ingestion, conflation, threading |
| UI | `feature:*`, `core:designsystem` | ~95% | Compose screens, ViewModels, design tokens |
| Platform | `composeApp`, `iosApp` | thin | Entry points, Swift facade (`TradeApi`), native APIs |

Dependencies point inward only. Domain has no UI or framework dependencies, so rules are testable in milliseconds and reusable from native SwiftUI screens if needed.

**Why MVVM + UDF instead of full MVI:** the screen has three independent state streams (quotes, research, order ticket). Keeping them separate means a price tick can never trigger re-rendering of the research list or the order form. A single MVI state object would force every tick through one reducer and one big diff.

## State management & performance
1. **Backpressure at the data boundary.** The repository folds raw ticks into a persistent map and emits at most one snapshot per 50 ms (≈20 fps, tunable), always on a background thread. Intermediate ticks are merged, never queued, so the UI can never fall behind the feed. *Display is "latest wins"; order validation always reads the freshest snapshot.*
2. **Minimal UI work per tick.** Rows have stable keys; each row reads only its own quote and is skipped if unchanged. Price flashes animate in the draw phase only (no recomposition or layout). A custom layout with tabular digits stops columns from jittering as numbers change width.
3. **Lifecycle-aware streams.** The feed pauses 5 s after the screen leaves the foreground and survives rotation without reconnecting.
4. **State preservation.** ViewModels survive configuration changes; scroll position and expanded cards use saveable state. Next step: `SavedStateHandle` for the order draft across process death.

## Cross-platform memory (Kotlin/Native)
- Kotlin/Native uses a **tracing garbage collector** with a shared heap (the old "freezing" model is gone), so the same coroutine code runs on iOS. The cost is **GC pauses under allocation pressure**, which a high-frequency feed creates. Mitigations: value classes and primitive `Long` prices (no boxing), primitive arrays on the hot path, persistent collections with structural sharing, and sampling to cut UI allocations ~10×.
- **Swift ↔ Kotlin boundary:** Flows are exposed as Swift `AsyncSequence` (SKIE) and tied to a Swift `Task`, so leaving a screen cancels the Kotlin collector. Swift closures capture `[weak self]` to avoid retain cycles that span both runtimes. The Swift-facing API is a small facade that uses Strings for prices, so floating-point values never cross the bridge.
- Verified with Instruments (Allocations/Leaks) on iOS and Android Studio Profiler + LeakCanary on Android as part of release benchmarks.

## Alternatives considered
- **Native UI per platform, shared logic only:** best platform fidelity, but ~2× UI effort and a risk of the two UIs diverging. Kept as a fallback per screen: the domain layer already works from SwiftUI (see `OrderTicketModel.swift`).
- **Flutter / React Native:** a second runtime and language next to the existing Kotlin/Swift stack; weaker access to native security APIs (Keystore/Keychain) that trading apps depend on.

## Consequences — business value
- **Time-to-market:** one implementation of UI, state and business rules for Android, iOS and Desktop. Features ship together instead of in sequence.
- **Consistency & compliance:** one `TradeValidator`, so a rule change (lot size, circuit band) lands on every platform in the same release, with one test suite.
- **Stability:** fixed-point maths removes a whole class of pricing bugs; conflation keeps the app responsive on budget devices during volatile market opens.
- **UX:** smooth 60/120 Hz scrolling during heavy ticking; a flash duration, refresh cadence and colour that are tunable design tokens.
- **Backend contract:** the app tolerates any tick rate. Backend can push raw ticks; a `sequence` number per quote lets the client detect gaps and request a resync.
- **Trade-offs accepted:** iOS engineers need Kotlin onboarding (mitigated by the facade + SPM binary distribution); a dependency on JetBrains' CMP release cadence.

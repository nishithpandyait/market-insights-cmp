# Commit & branching plan (trunk-based, short-lived branches)

Make these commits yourself, in this order, so the history tells the story of the design.
Each branch → PR into `main` (squash or rebase-merge), with CI green.

| # | Branch | Commit message (Conventional Commits) | Files |
|---|---|---|---|
| 1 | `chore/build-setup` | `chore(build): Gradle KTS, version catalog, convention plugin` | settings, root build, `gradle/`, `build-logic/`, `.gitignore` |
| 2 | `feat/model` | `feat(model): fixed-point Price and market domain types` | `core/model` |
| 3 | `feat/trade-validator` | `feat(domain): TradeValidator with pre-trade checks` | `core/domain/src/commonMain` |
|   |   | `test(domain): validator rules, overflow and precision` | `core/domain/src/commonTest` |
| 4 | `feat/market-feed` | `feat(data): mock high-frequency market source` | `MockMarketDataSource.kt` |
|   |   | `perf(data): conflate ticks to frame budget off main thread` | `MarketFeedRepository.kt`, test |
|   |   | `feat(data): research repository` | `ResearchRepository.kt` |
| 5 | `feat/design-system` | `feat(designsystem): theme and PriceTicker custom layout` | Theme, PriceTicker |
|   |   | `perf(designsystem): draw-phase tick flash` | TickFlash |
| 6 | `feat/market-insights-screen` | `feat(insights): ViewModel with split state streams` | ViewModel, UiState, test |
|   |   | `feat(insights): live market + research screen and order ticket` | Screen, formatting |
|   |   | `perf(insights): compose stability config and compiler reports` | `compose_stability.conf`, gradle |
| 7 | `feat/app-shell` | `feat(app): Android, Desktop and iOS entry points` | `composeApp` |
| 8 | `feat/ios-interop` | `feat(ios): Swift facade, SKIE, XCFramework + SPM manifest` | `TradeApi.kt`, `iosApp/` |
| 9 | `ci/github-actions` | `ci: JVM, Android and iOS simulator jobs` | `.github/` |
| 10 | `docs/adr-review` | `docs: ADR-001 architecture decision record` | `docs/ADR-001…` |
|   |   | `docs: mentoring code review for ResearchViewModel` | `docs/CODE_REVIEW.md`, README |

Then tag: `git tag -a v0.1.0 -m "Assessment submission"` and push the tag.

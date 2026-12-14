# PR Review: `ResearchViewModel` — fetch research calls

```kotlin
// Submitted
class ResearchViewModel {
    var researchCalls = mutableListOf<String>()
    fun fetchCalls() {
        GlobalScope.launch {
            val result = api.getCalls() // suspending function
            researchCalls = result
        }
    }
}
```

**Summary:** Thanks for getting this up! The happy path works, but a few habits from classic Android behave differently in KMP and in declarative UI. These are very common when making the switch, so I've explained the *why* behind each comment, not only the fix. 🙂 Items 1–2 are blocking; the rest we can pair on.

---

### 1. 🔴 `GlobalScope.launch` — lifecycle & structured concurrency
`GlobalScope` lives as long as the whole app process. If the user leaves the screen, the request keeps running, and the coroutine keeps a reference to this ViewModel → a **memory leak**. It also can't be cancelled or controlled in tests.

**Fix:** extend `androidx.lifecycle.ViewModel` (it's multiplatform now, so the same class works on iOS) and use `viewModelScope`. It's cancelled automatically when the screen is destroyed.
> 📚 Concept: *structured concurrency*: every coroutine has a parent that owns its lifetime. If you ever find yourself typing `GlobalScope`, ask "who should own this work?"

### 2. 🔴 `mutableListOf` is not observable
Compose (and SwiftUI) re-render when **observable state** changes. A plain `MutableList` sends no signal, so the screen will never update. Even `mutableStateListOf` would tie this ViewModel to Compose and wouldn't work for a SwiftUI screen.

**Fix:** expose a `StateFlow`. Compose collects it with `collectAsStateWithLifecycle()`; Swift collects it as an `AsyncSequence`.

### 3. 🟠 Mutable state is public
`var researchCalls` can be changed by anyone, from anywhere. Use the *backing property* pattern: `private val _state = MutableStateFlow(...)` and `val state: StateFlow<...> = _state.asStateFlow()`. The ViewModel is the **single source of truth**; the UI only reads state and sends events (unidirectional data flow).

### 4. 🟠 Threading / data race
`GlobalScope.launch` runs on `Dispatchers.Default` (a background pool) while the UI reads the list on the main thread. That's a race that can crash with `ConcurrentModificationException`. `viewModelScope` runs on Main; the repository should switch dispatchers internally if it does blocking work (*main-safety*), so callers never need to think about it.

### 5. 🟠 No loading or error state
If `getCalls()` throws, the exception is lost and the user sees an empty screen forever. In declarative UI, **the screen is a function of state**, so model every state the user can see:

```kotlin
sealed interface ResearchUiState {
    data object Loading : ResearchUiState
    data class Content(val calls: ImmutableList<ResearchCall>) : ResearchUiState
    data class Error(val message: String) : ResearchUiState
}
```

### 6. 🟡 Types & testability
- `result` is most likely `List<String>`, so assigning it to a `MutableList` var won't compile.
- `String` loses meaning. A `ResearchCall` domain model (analyst, instrument, rating, target) is self-documenting and type-safe.
- `api` comes from nowhere. Inject a `ResearchRepository` through the constructor so tests can pass a fake.

---

### Suggested version

```kotlin
class ResearchViewModel(
    private val repository: ResearchRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ResearchUiState>(ResearchUiState.Loading)
    val state: StateFlow<ResearchUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.value = ResearchUiState.Loading
            _state.value = try {
                ResearchUiState.Content(repository.getCalls().toImmutableList())
            } catch (e: CancellationException) {
                throw e // never swallow cancellation
            } catch (e: Exception) {
                ResearchUiState.Error(e.message ?: "Couldn't load research calls")
            }
        }
    }
}
```

> ⚠️ Why not `runCatching { }`? It also catches `CancellationException`, so a cancelled coroutine would show an *error* instead of stopping quietly. It's a classic KMP/coroutines trap.

### Stretch goal: make it reactive
If research calls can be pushed live, let the repository return a `Flow` and derive state from it:

```kotlin
val state: StateFlow<ResearchUiState> = repository.observeCalls()
    .map<List<ResearchCall>, ResearchUiState> { ResearchUiState.Content(it.toImmutableList()) }
    .catch { emit(ResearchUiState.Error(it.message ?: "Error")) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResearchUiState.Loading)
```
`WhileSubscribed(5_000)` keeps the stream alive through rotation but stops it when the app goes to the background.

### Tests to add (in `commonTest`, so they run on Android, JVM and iOS)
- Success: `Loading` → `Content` (use `runTest` + Turbine, `Dispatchers.setMain(StandardTestDispatcher())`).
- Failure: `Loading` → `Error` with the message.

See `MarketInsightsViewModelTest` in this repo for a working example. Happy to pair on this. Ping me anytime! 👍
